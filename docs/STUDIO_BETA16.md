# Beta.16 update experience
Physical Android screenshot of beta.14/15 update offer showed the actual
download progressing at 43%. Install completion was not yet confirmed.
The new compact branded update dialog uses clear version and size badges,
bounded, scrollable release notes, prominent action buttons, progress,
verification, retry, cancellation, and Android's installation confirmation.
Home automatically checks on cold launch, on resumed foreground and every
90 seconds while active (20-second process-local request coalescing). Later
suppresses the same version for 30 minutes in the current process. No background
or editor polling, no silent installs. Existing versions retain their old
six-hour check throttle; use manual Check for updates once to install beta.16.
The separate Third-party notices settings row is removed; required licenses,
credits and source offer remain reachable from Settings > About EmoCut >
Licenses & credits, and all bundled documents and repository licenses are retained.
Package org.emocut.motion, stable signer and effect catalog/approved hero unchanged.
Host tests passed; physical beta.16 popup and next-version installation still
require device testing.
