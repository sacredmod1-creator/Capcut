// SPDX-License-Identifier: AGPL-3.0-or-later
//! A per-property graph edit goes through the same native batch command used by
//! the app. Verify exact property/time/value preservation and one-step undo.
use concat_project::commands::{Command, NewMedia};
use concat_project::model::{KeyEase, KeyProperty, MediaKind};
use concat_project::{DocumentSettings, Editor};

#[test]
fn per_property_curve_edit_preserves_other_keys_and_undoes_atomically() {
    let settings = DocumentSettings { name: "Motion graph proof".into(), width:1080, height:1920,
        rate_num:30, rate_den:1, canvas:[0,0,0,255] };
    let mut editor = Editor::with_video(settings.video());
    let track = editor.project().active().tracks[0].id.clone();
    let media = editor.apply(Command::AddMedia { item: NewMedia {
        path: "/private/generated-motion-graph.png".into(), name: "Proof image".into(),
        duration: None, kind: MediaKind::Image, width: Some(1080), height: Some(1920),
        frame_rate: None, frame_rate_fraction: None, video_codec: None, audio_codec: None,
        has_audio: false, audio_tracks: Vec::new(), origin: None, color_space: Default::default(),
    }}).unwrap().created_id.unwrap();
    editor.apply(Command::AddClipsInSequence { media_ids:vec![media], track_id:Some(track), start:0.0, ripple:true }).unwrap();
    let id = editor.project().active().clips[0].id.clone();
    let baseline = [
        (KeyProperty::Scale,0.0,1.0,KeyEase::LINEAR),
        (KeyProperty::Scale,0.4,1.3,KeyEase::IN),
        (KeyProperty::Scale,1.0,2.0,KeyEase::OUT),
        (KeyProperty::Rotation,0.2,0.0,KeyEase::LINEAR),
        (KeyProperty::Rotation,0.65,60.0,KeyEase::OUT),
    ];
    for (property,at,value,ease) in baseline {
        editor.apply(Command::SetClipKey {clip_id:id.clone(),property,at,value,ease}).unwrap();
    }
    let before = editor.project().active().clip(&id).unwrap().keys.clone();
    let batch: Vec<Command> = serde_json::from_value(serde_json::json!([
        {"op":"setClipKey","clipId":id,"property":"rotation","at":0.65,"value":60.0,"ease":[0.42,0.0,0.58,1.0]}
    ])).unwrap();
    editor.apply(Command::Batch {commands:batch}).unwrap();
    let after = editor.project().active().clip(&id).unwrap().keys.clone();
    assert_eq!(after.len(),before.len());
    for (old,new) in before.iter().zip(&after) {
        assert_eq!((old.property,old.at,old.value),(new.property,new.at,new.value));
        if old.property == KeyProperty::Rotation && old.at == 0.65 {
            assert_eq!(new.ease,KeyEase::IN_OUT);
        } else {
            assert_eq!(old.ease,new.ease);
        }
    }
    let saved = editor.to_document(&settings);
    let reopened = Editor::from_document(&saved).unwrap();
    assert_eq!(reopened.project().active().clip(&id).unwrap().keys,after);
    editor.undo();
    assert_eq!(editor.project().active().clip(&id).unwrap().keys,before);
}
