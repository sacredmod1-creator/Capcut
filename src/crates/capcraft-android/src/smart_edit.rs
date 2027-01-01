// SPDX-License-Identifier: AGPL-3.0-or-later
//! A reviewed Smart Edit plan edits picture clips only. A main-track ripple
//! would normally move *all* other linked rows, even independent soundtrack
//! clips; temporarily turn model-level linkage off within the atomic batch and
//! restore it before commit. The app-wide linkage preference is not changed.

use std::collections::{HashMap, HashSet};
use concat_project::Command;
use concat_project::commands::{ClipPatch, TrimEdge};
use concat_project::model::{Clip, ClipKind, KeyProperty, Timeline};

const MAX_SHOTS: usize = 32;
const MAX_OPS: usize = 384;
const MIN_SHOT: f64 = 0.65;

fn near(value: f64, target: f64) -> bool { (value-target).abs() < 0.00001 }
fn pristine(c: &Clip) -> bool {
    c.kind == ClipKind::Image && c.keys.is_empty() && c.speed_curve.is_none()
       && near(c.speed,1.0) && near(c.scale,1.0) && near(c.offset_x,0.0)
       && near(c.offset_y,0.0) && near(c.rotation,0.0) && near(c.opacity,1.0)
       && near(c.stretch_x,1.0) && near(c.stretch_y,1.0)
       && !c.flip_h && !c.flip_v && c.crop.is_none() && c.mask.is_none()
       && c.cutout.is_none() && c.stabilize.is_none() && c.enhanced.is_none()
}
fn timing_safe(c: &Clip) -> bool {
    pristine(c) && c.video_effects.is_empty() && c.filters.is_empty()
        && c.transition_in.is_none() && near(c.fade_in,0.0) && near(c.fade_out,0.0)
        && c.background.is_none() && c.extra.is_empty()
}

/// Validate the generated operations again against the *locked current model*.
/// Unknown or stale operations are rejected before mutation.
pub(crate) fn checked_commands(timeline: &Timeline, mut commands: Vec<Command>) -> Result<Vec<Command>,String> {
    let fail = |message: &str| Err(message.to_owned());
    if commands.is_empty() || commands.len()>MAX_OPS {return fail("Smart Edit has no changes or too many operations")}
    let Some(main) = timeline.tracks.first() else {return fail("No main picture track")};
    let mut shots:Vec<&Clip> = timeline.clips.iter().filter(|c|c.track_id==main.id).map(|c|c.as_ref()).collect();
    shots.sort_by(|a,b|a.start.total_cmp(&b.start));
    if shots.is_empty() || shots.len()>MAX_SHOTS || shots.iter().any(|c| !matches!(c.kind,ClipKind::Image|ClipKind::Video)) {
        return fail("Smart Edit requires 1–32 main pictures");
    }
    let ids:HashMap<&str,&Clip>=shots.iter().map(|c|(c.id.as_str(),*c)).collect();
    let mut trims=HashMap::<&str,f64>::new();
    let mut patched=HashSet::new();
    for command in &commands {
        match command {
            Command::TrimClip{clip_id,edge,delta,ripple}=>{
                let Some(c)=ids.get(clip_id.as_str()) else {return fail("Smart Edit only targets the current main pictures")};
                if *edge!=TrimEdge::End || !*ripple || !delta.is_finite() || delta.abs()>1.40001
                   || !timing_safe(c) || c.duration+delta<MIN_SHOT-1e-6 || trims.insert(clip_id.as_str(),*delta).is_some(){
                    return fail("Smart Edit timing is not safe for this clip");
                }
            }
            Command::SetClipKey{clip_id,property,at,value,..}=>{
                let Some(c)=ids.get(clip_id.as_str()) else {return fail("Smart Edit only targets the current main pictures")};
                if *property!=KeyProperty::Scale || !(0.0..=1.0).contains(at) || !(0.94..=1.0).contains(value) || !pristine(c) {
                    return fail("Smart Edit will not overwrite manual framing");
                }
            }
            Command::UpdateClip{clip_id,patch}=>{
                let Some(c)=ids.get(clip_id.as_str()) else {return fail("Smart Edit only targets the current main pictures")};
                if !patched.insert(clip_id.as_str()){return fail("Duplicate Smart Edit clip patch")}
                let mut untouched=patch.clone();
                let chain=untouched.video_effects.take();
                let transition=untouched.transition_in.take();
                if untouched!=ClipPatch::default() || (chain.is_none()&&transition.is_none()) {
                    return fail("Smart Edit may only append effects and add a new transition");
                }
                if let Some(chain)=chain {
                    if chain.len()>6 || chain.len()<=c.video_effects.len() || !chain.starts_with(&c.video_effects) {
                        return fail("Smart Edit will not overwrite existing effects");
                    }
                }
                if let Some(transition)=transition {
                    let Some(transition)=transition else {return fail("Smart Edit will not clear a transition")};
                    if c.transition_in.is_some() || !transition.duration.is_finite() || !(0.1..=0.35).contains(&transition.duration) {
                        return fail("Smart Edit will not replace an existing transition");
                    }
                }
            }
            _=>return fail("Unexpected Smart Edit command")
        }
    }
    if !trims.is_empty(){
        if shots.iter().any(|c|!timing_safe(c)||c.duration<MIN_SHOT-1e-6) ||
            timeline.clips.iter().any(|c|c.track_id!=main.id && (c.kind!=ClipKind::Audio || c.detached_from.is_some())){
            return fail("Smart Edit keeps timing when manual pictures or linked layers are present");
        }
        let mut next=0.0f64;
        let mut shift=0.0f64;
        for shot in shots {
            if (shot.start-next).abs()>1e-6 || shift.abs()>0.70001 {
                return fail("Smart Edit requires continuous photo cuts and bounded shifts");
            }
            next+=shot.duration;
            shift+=trims.get(shot.id.as_str()).copied().unwrap_or(0.0);
        }
        if shift.abs()>0.000001 {return fail("Smart Edit must preserve total picture duration")}
        // Drop borrowed refs before moving the parsed commands.
        drop(trims);drop(patched);
        if timeline.linkage {
            let timeline_id=timeline.id.clone();
            commands.insert(0,Command::SetTimelineLinkage{timeline_id:timeline_id.clone(),on:false});
            commands.push(Command::SetTimelineLinkage{timeline_id,on:true});
        }
    }
    Ok(commands)
}

#[cfg(test)]
mod tests {
    use super::*;
    use concat_project::Editor;
    use concat_project::commands::NewMedia;
    use concat_project::model::{MediaKind,ColorSpace};

    fn media(editor:&mut Editor,path:&str,kind:MediaKind,duration:Option<f64>)->String{
        editor.apply(Command::AddMedia{item:NewMedia {
            path:path.into(),name:path.into(),duration,kind,width:None,height:None,
            frame_rate:None,frame_rate_fraction:None,video_codec:None,audio_codec:None,
            has_audio:kind==MediaKind::Audio,audio_tracks:vec![],origin:None,color_space:ColorSpace::Sdr
        }}).unwrap().created_id.unwrap()
    }
    fn add(editor:&mut Editor,media_id:&str,track:usize,start:f64)->String{
        let track_id=editor.project().active().tracks[track].id.clone();
        editor.apply(Command::AddClip{media_id:media_id.into(),track_id,start,ripple:false}).unwrap().created_id.unwrap()
    }
    fn fixture()->(Editor,String,String,String){
        let mut e=Editor::new();
        let still=media(&mut e,"/synthetic-photo.png",MediaKind::Image,None);
        let audio=media(&mut e,"/synthetic-audio.wav",MediaKind::Audio,Some(2.0));
        let a=add(&mut e,&still,0,0.0);
        let b=add(&mut e,&still,0,5.0);
        let sound=add(&mut e,&audio,1,5.2);
        (e,a,b,sound)
    }
    fn cuts(a:&str,b:&str)->Vec<Command>{
        vec![
            Command::TrimClip{clip_id:a.into(),edge:TrimEdge::End,delta:0.5,ripple:true},
            Command::TrimClip{clip_id:b.into(),edge:TrimEdge::End,delta:-0.5,ripple:true},
        ]
    }
    #[test]
    fn soundtrack_is_preserved_and_undo_is_atomic(){
        let (mut e,a,b,sound)=fixture();
        let before=e.project().clone();
        let clip=before.active().clip(&sound).unwrap().clone();
        assert!(before.active().linkage);
        // Demonstrate the exact pre-existing unsafe main-ripple behavior.
        e.apply(Command::Batch{commands:cuts(&a,&b)}).unwrap();
        assert_ne!(e.project().active().clip(&sound).unwrap().start,clip.start);
        assert!(e.undo());assert_eq!(e.project(),&before);
        let safe=checked_commands(e.project().active(),cuts(&a,&b)).unwrap();
        assert!(matches!(safe.first(),Some(Command::SetTimelineLinkage{on:false,..})));
        assert!(matches!(safe.last(),Some(Command::SetTimelineLinkage{on:true,..})));
        e.apply(Command::Batch{commands:safe}).unwrap();
        let after=e.project().active();
        assert_eq!(after.clip(&sound).unwrap(),&clip);
        assert_eq!(after.clip(&a).unwrap().duration,5.5);
        assert_eq!(after.clip(&b).unwrap().start,5.5);
        assert_eq!(after.clip(&b).unwrap().duration,4.5);
        assert!(after.linkage);
        assert!(e.undo());assert_eq!(e.project(),&before);
    }
    #[test]
    fn rejects_unsafe_or_unbalanced_plan(){
        let (mut e,a,b,sound)=fixture();
        assert!(checked_commands(e.project().active(),cuts(&a,&sound)).is_err());
        assert!(checked_commands(e.project().active(),cuts(&a,&b)[0..1].to_vec()).is_err());
        let bad=Command::UpdateClip{clip_id:a.clone(),patch:ClipPatch{volume:Some(0.0),..Default::default()}};
        assert!(checked_commands(e.project().active(),vec![bad]).is_err());
        let command:Command=serde_json::from_value(serde_json::json!({"op":"setClipKey","clipId":a,"property":"scale","at":0,"value":1.2})).unwrap();
        assert!(checked_commands(e.project().active(),vec![command]).is_err());
        e.apply(Command::SetTimelineLinkage{timeline_id:e.project().active_timeline_id.clone(),on:false}).unwrap();
        let safe=checked_commands(e.project().active(),cuts(&a,&b)).unwrap();
        assert_eq!(safe.len(),2,"Existing off linkage must remain off");
        e.apply(Command::Batch{commands:safe}).unwrap();assert!(!e.project().active().linkage);
    }
}
