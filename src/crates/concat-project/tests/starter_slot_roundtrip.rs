// SPDX-License-Identifier: AGPL-3.0-or-later
//! Exact Kotlin SlotTemplate.commands output applied to the native project
//! editor with replacement stills and videos of different source durations.
use concat_project::commands::{Command, NewMedia, TrimEdge};
use concat_project::model::{MediaKind, VideoSettings};
use concat_project::{DocumentSettings, Editor};
use serde_json::Value;

fn close(a: f64, b: f64) {
    assert!((a-b).abs() <= 0.000002, "{a} != {b}");
}
fn num(v: &Value) -> f64 { v.as_f64().expect("fixture number") }
fn real(v: &Value) -> f64 { num(v)/1_000_000.0 }

#[test]
fn bundled_starter_slots_use_actual_native_commands_and_survive_reopen() {
    let fixture: Value=serde_json::from_str(include_str!("fixtures/quick_create_commands.json")).unwrap();
    let entries=fixture.as_array().unwrap();
    assert_eq!(entries.len(),5);
    let mut total_slots=0;
    for entry in entries {
        let label=entry["id"].as_str().unwrap();
        let recipe=&entry["recipe"];
        let slots=entry["expected"].as_array().unwrap();
        total_slots+=slots.len();
        let settings=DocumentSettings{
            name:recipe["title"].as_str().unwrap().to_owned(),
            width:1080,height:1920,rate_num:30,rate_den:1,canvas:[0,0,0,255],
        };
        let video:VideoSettings=settings.video();
        let mut editor=Editor::with_video(video);
        let track=editor.project().active().tracks[0].id.clone();
        let mut media=Vec::new();
        for i in 0..slots.len(){
            let still=i%3==0;
            let short=i%3==1;
            let path=format!("/private/generated-fixture-{i}.{}",if still{"jpg"}else{"mp4"});
            let item=NewMedia{
                path,
                name:format!("Replacement {i}"),
                duration:if still{None}else if short{Some(0.35)}else{Some(5.0)},
                kind:if still{MediaKind::Image}else{MediaKind::Video},
                width:Some(1080),height:Some(1920),frame_rate:if still{None}else{Some(30.0)},
                frame_rate_fraction:if still{None}else{Some("30/1".into())},
                video_codec:if still{None}else{Some("h264".into())},
                audio_codec:if still{None}else{Some("aac".into())},
                has_audio:!still,audio_tracks:Vec::new(),origin:None,color_space:Default::default(),
            };
            media.push(editor.apply(Command::AddMedia{item}).unwrap().created_id.unwrap());
        }
        editor.apply(Command::AddClipsInSequence{media_ids:media,track_id:Some(track.clone()),start:0.0,ripple:true}).unwrap();
        let mut original=editor.project().active().clips.iter().collect::<Vec<_>>();
        original.sort_by(|a,b|a.start.total_cmp(&b.start));
        let ids=original.iter().map(|c|c.id.clone()).collect::<Vec<_>>();
        assert_eq!(ids.len(),slots.len(),"{label}");
        for (i,id) in ids.iter().enumerate(){
            let duration=editor.project().active().clip(id).unwrap().duration;
            editor.apply(Command::TrimClip{clip_id:id.clone(),edge:TrimEdge::End,
                delta:real(&slots[i]["duration_us"])-duration,ripple:true}).unwrap();
        }
        let commands=entry["commands"].as_array().unwrap().iter().map(|value|{
            let mut v=value.clone();
            let placeholder=v["clipId"].as_str().unwrap().strip_prefix("slot-").unwrap().parse::<usize>().unwrap()-1;
            v["clipId"]=Value::String(ids[placeholder].clone());
            serde_json::from_value::<Command>(v).unwrap()
        }).collect();
        editor.apply(Command::Batch{commands}).unwrap();
        let mut cursor=0.0;
        for (i,id) in ids.iter().enumerate(){
            let expected=&slots[i];let clip=editor.project().active().clip(id).unwrap();
            close(clip.start,cursor);close(clip.duration,real(&expected["duration_us"]));cursor+=clip.duration;
            assert_eq!(clip.muted,Some(true),"{label} slot {i} must be silent");
            let ts=expected["transform"].as_array().unwrap();
            for (a,b) in [clip.scale,clip.offset_x,clip.offset_y,clip.rotation,clip.stretch_x,clip.stretch_y,clip.opacity].into_iter().zip(ts){close(a,real(b));}
            let effects=expected["effects"].as_array().unwrap();
            assert_eq!(clip.video_effects.len(),effects.len());
            for (actual,e) in clip.video_effects.iter().zip(effects){
                assert_eq!(actual.id,e["id"].as_str().unwrap());
                assert_eq!(actual.enabled,e["enabled"].as_bool().unwrap());
                for (key,value) in e["params"].as_object().unwrap(){close(actual.params[key],real(value));}
            }
            let keys=expected["keys"].as_array().unwrap();
            assert_eq!(clip.keys.len(),keys.len());
            for (actual,key) in clip.keys.iter().zip(keys){
                close(actual.at,real(&key["at"]));close(actual.value,real(&key["value"]));
                assert_eq!(serde_json::to_value(&actual.property).unwrap(),key["property"]);
            }
            if expected["transition"].is_null(){assert!(clip.transition_in.is_none());}
            else{
                let actual=clip.transition_in.as_ref().unwrap();let e=&expected["transition"];
                assert_eq!(actual.id,e["id"].as_str().unwrap());
                close(actual.duration,real(&e["duration_us"]));
                for (key,value) in e["params"].as_object().unwrap(){close(actual.params[key],real(value));}
            }
        }
        let saved=editor.to_document(&settings);
        let reopened=Editor::from_document(&saved).expect("starter must reopen as editable project");
        assert_eq!(editor.project(),reopened.project(),"{label} lost native settings");
        println!("PASS {label}: {} replacement slots, {cursor:.3}s, exact native command round-trip",ids.len());
    }
    assert_eq!(total_slots,23);
}
