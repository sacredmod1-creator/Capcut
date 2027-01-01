# Studio 1.0.2 catalogue search

The effects and filters shelf now indexes package names, categories and IDs once when its installed catalogue changes. The query is normalized once, then ranked using six stable buckets. Results are memoized by the catalogue/query/selection inputs, and the lazy grid keys are stable package IDs rather than transient indices. Changing intensity or previewing an effect does not re-tokenize the full catalogue. Search displays a result count and a clear empty state; original favorites, recents, local presets, motion previews and imported look flow remain supported.

The native effect definitions, cover artwork and rendered motion sequences are unchanged by this update. Host regression checks cover 607 distinct synthetic catalogue entries, ranking parity, stable ties and duplicate/stale ID handling. Android compile and emulator interaction need to pass before the release is published; physical-phone FPS and memory are not inferred from host results.
