// SPDX-License-Identifier: AGPL-3.0-or-later
//! Native CPU vector painter tests: no image/sticker or app preview mock.
use concat_text::{Figure, ShapeStyle, render_shape, render_shape_frame};
use std::collections::HashSet;

const FIGURES: [(Figure, &str); 23] = [
    (Figure::Square, "square"), (Figure::Circle, "circle"), (Figure::Triangle, "triangle"),
    (Figure::Parallelogram, "parallelogram"), (Figure::Trapezoid, "trapezoid"),
    (Figure::Line, "line"), (Figure::Arrow, "arrow"), (Figure::Star, "star"),
    (Figure::Heart, "heart"), (Figure::Hexagon, "hexagon"), (Figure::Diamond, "diamond"),
    (Figure::RoundedRectangle, "roundedrectangle"), (Figure::Ellipse, "ellipse"),
    (Figure::Pentagon, "pentagon"), (Figure::Octagon, "octagon"), (Figure::Chevron, "chevron"),
    (Figure::BlockArrow, "blockarrow"), (Figure::Plus, "plus"), (Figure::Crescent, "crescent"),
    (Figure::Ring, "ring"), (Figure::Sparkle, "sparkle"),
    (Figure::Lightning, "lightning"), (Figure::SpeechBubble, "speechbubble"),
];

#[test]
fn motion_shapes_native_render_and_optional_proof() {
    let proof = std::env::var_os("EMOCUT_SHAPE_PROOF_DIR").map(std::path::PathBuf::from);
    if let Some(dir) = &proof { std::fs::create_dir_all(dir).unwrap(); }
    let mut silhouettes = HashSet::new();
    for (figure, id) in FIGURES {
        let mut style = ShapeStyle {
            figure, size: 0.58, fill: "#49d3c5".into(),
            stroke: String::new(), stroke_width: 0.018,
        };
        let frame = render_shape_frame(&style, 257, 241).expect(id);
        let alpha = |x: usize, y: usize| frame.rgba[(y * 257 + x) * 4 + 3];
        assert_eq!(alpha(0,0), 0, "{id} transparent canvas");
        let covered = frame.rgba.chunks_exact(4).filter(|p| p[3] >= 128).count();
        assert!(covered > 80, "{id} visible; pixels={covered}");
        assert!(frame.block_width > 0 && frame.block_height > 0, "{id} bounds");
        assert!(silhouettes.insert(frame.rgba.clone()), "{id} duplicate silhouette");
        if id == "ring" {
            assert_eq!(alpha(128,120), 0, "ring must have a true transparent hole");
            assert!(alpha(176,120) > 200, "ring has a solid band");
        }
        if id == "crescent" { assert_eq!(alpha(128,120),0,"crescent hollow center"); }
        if id == "roundedrectangle" {
            assert_eq!(alpha(60,74),0,"rounded rectangle corner is not square");
            assert!(alpha(128,120)>240);
        }
        // Partial-alpha fill and outline-only form are editable, not opaque pixels.
        style.fill = "#49d3c580".into();
        let translucent = render_shape_frame(&style,257,241).unwrap();
        assert!(translucent.rgba.chunks_exact(4).filter(|p|p[3]>0).all(|p|p[3]<=128),"{id} fill alpha");
        style.fill.clear();
        style.stroke = "#ff9e65".into();
        let outline = render_shape_frame(&style,257,241).unwrap();
        assert!(outline.rgba.chunks_exact(4).any(|p|p[3]>200),"{id} outline");
        if id == "ring" { assert_eq!(outline.rgba[(120*257+128)*4+3],0); }
        // Other aspect ratios and chosen sizes remain supported.
        style.size = 0.32;
        let landscape = render_shape_frame(&style,321,179).unwrap();
        assert!(landscape.block_width < frame.block_width);
        assert!(landscape.rgba.chunks_exact(4).any(|p|p[3]>128),"{id} landscape");
        if let Some(dir) = &proof {
            style.size = 0.58;
            style.fill = "#49d3c5".into();
            style.stroke = "#c2fff3".into();
            style.stroke_width = 0.01;
            std::fs::write(dir.join(format!("{id}.png")), render_shape(&style,257,241).unwrap().png).unwrap();
        }
    }
    assert_eq!(silhouettes.len(),23);
}
