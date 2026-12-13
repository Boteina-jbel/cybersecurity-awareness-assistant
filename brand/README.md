# CyberGuard AI — brand assets

Every asset here is generated from the app's real mark — the same geometry as
[`mobile/src/components/CyberShieldLogo.tsx`](../mobile/src/components/CyberShieldLogo.tsx)
(circular ring → rounded-square badge → shield-lock glyph) and the palette in
[`mobile/src/theme/colors.ts`](../mobile/src/theme/colors.ts).

Nothing was drawn by hand: the SVG sources in [`source/`](source) build the whole set, so
regenerating or restyling is a one-line command.

## Files

| File | Size | Use it for |
|---|---|---|
| `cyberguard-icon.svg` · `cyberguard-icon-1024.png` | 1024 × 1024 | App icon master, store listing |
| `cyberguard-icon-512.png` | 512 × 512 | Play Store / PWA icon |
| `cyberguard-icon-192.png` | 192 × 192 | Android launcher, GitHub avatar, README header |
| `cyberguard-icon-64.png` · `cyberguard-icon-32.png` | 64 / 32 | Favicon, small UI chrome |
| `cyberguard-mark.svg` · `.png` | 1024 × 1024 | Mark alone — watermarks, avatars, slides |
| `cyberguard-mark-light.svg` · `.png` | 1024 × 1024 | Mark alone on white backgrounds |
| `cyberguard-logo.svg` · `.png` | 1000 × 400 @2× | Horizontal lockup for **dark** backgrounds |
| `cyberguard-logo-light.svg` · `.png` | 1000 × 400 @2× | Horizontal lockup for **white / print** |
| `cyberguard-logo-card.svg` · `.png` | 1040 × 400 @2× | Lockup already on a navy card — safe on any page background |
| `cyberguard-logo-stacked.svg` · `-light` | 760 × 620 @2× | Vertical lockup — posters, title slides, report covers |
| `cyberguard-wordmark.svg` · `-light` | 1000 × 240 @2× | Text only, when the mark is already beside it |
| `cyberguard-social-1280x640.svg` · `.png` | 1280 × 640 @2× | GitHub social preview / Open Graph image |
| `preview.html` | — | Open in a browser to see every asset on dark and light |

**Rule of thumb:** `icon` = square app/press, `mark` = no text, `logo` = mark + wordmark,
`stacked` = narrow or vertical space. Use the `-light` variants only on white or light paper.

## Regenerating

```powershell
node brand/source/build.mjs     # writes the 10 SVGs into brand/
```

Then screenshot each SVG to PNG at its intrinsic size (transparent background):

```powershell
$chrome = "C:\Program Files\Google\Chrome\Application\chrome.exe"
$out    = (Resolve-Path brand).Path

function Shot($src, $png, $w, $h, $scale) {
  & $chrome --headless=new --disable-gpu --hide-scrollbars --default-background-color=00000000 `
    --force-device-scale-factor=$scale --window-size="$w,$h" `
    --screenshot="$out\$png" "file:///$src" 2>$null | Out-Null
}

# SVG renders at its intrinsic size — the window must match it exactly
Shot "$out/cyberguard-logo.svg"              'cyberguard-logo.png'           1000 400 2
Shot "$out/cyberguard-logo-light.svg"        'cyberguard-logo-light.png'     1000 400 2
Shot "$out/cyberguard-logo-card.svg"         'cyberguard-logo-card.png'      1040 400 2
Shot "$out/cyberguard-social-1280x640.svg"   'cyberguard-social-1280x640.png' 1280 640 2

# The icon must be scaled by an <img> at the exact target size —
# opening the SVG directly in a small window crops it instead of scaling it.
$s = 192
"<body style='margin:0'><img src='file:///$out/cyberguard-icon.svg' width='$s' height='$s'></body>" |
  Set-Content "$env:TEMP/icon-$s.html" -Encoding UTF8
Shot "$env:TEMP/icon-$s.html" 'cyberguard-icon-192.png' $s $s 1
```

> Do not name the helper `R` — that collides with the `Invoke-History` alias in PowerShell.

## Palette

| Token | Hex | Where |
|---|---|---|
| Background | `#071426` | App background, icon field |
| Primary | `#00D4FF` | Ring, badge border, shield glyph |
| Accent | `#00E5A8` | Gradient end, highlights |
| Ink | `#071426` | Glyph in the light variants |
