# Contrast calculations

WCAG relative luminance, sRGB. Cells are **before → after**, rounded to two decimals. This is a token matrix, not a rendered-screen audit; some combinations are not used. Gradients are bounded by their endpoints. Flat sections now inherit their parent background.

| Text / background | Ink | InkElevated | SurfaceLow | Surface | SurfaceHigh | SurfaceHighest |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Primary text | 17.57 → 17.57 | 17.05 → 17.05 | 16.43 → 16.43 | 15.99 → 15.99 | 14.93 → 14.93 | 13.76 → 13.76 |
| Secondary text | 7.52 → 7.52 | 7.30 → 7.30 | 7.03 → 7.03 | 6.84 → 6.84 | 6.39 → 6.39 | 5.89 → 5.89 |
| Muted text | 4.07 → 6.24 | 3.95 → 6.05 | 3.81 → 5.83 | 3.71 → 5.68 | 3.46 → 5.30 | 3.19 → 4.88 |
| Action text | 4.58 → 7.54 | 4.45 → 7.32 | 4.28 → 7.05 | 4.17 → 6.86 | 3.90 → 6.41 | 3.59 → 5.91 |
| Profit | 11.27 → 11.27 | 10.94 → 10.94 | 10.54 → 10.54 | 10.26 → 10.26 | 9.58 → 9.58 | 8.83 → 8.83 |
| Loss | 6.70 → 6.70 | 6.50 → 6.50 | 6.27 → 6.27 | 6.10 → 6.10 | 5.70 → 5.70 | 5.25 → 5.25 |
| Warning | 11.29 → 11.29 | 10.96 → 10.96 | 10.56 → 10.56 | 10.28 → 10.28 | 9.60 → 9.60 | 8.85 → 8.85 |
| White | 19.92 → 19.92 | 19.33 → 19.33 | 18.62 → 18.62 | 18.13 → 18.13 | 16.93 → 16.93 | 15.60 → 15.60 |

## Explicit button, selected and tinted examples

| Pair / underlying surface | Before | After |
| --- | ---: | ---: |
| Primary button white / violet | 4.35 | 7.30 |
| Material primary content / primary | 4.35 | 7.54 |
| Disabled primary text / fill, over Ink | 8.14 | 6.39 |
| Danger button loss / fill, over Ink | 5.79 | 5.41 |
| Selected segment white / violet 22% over SurfaceLow | 14.67 | 14.67 |
| Calendar selected loss / violet 35% over Ink | 4.47 | 11.72 |
| Calendar selected flat result / violet 35% over Ink | 2.72 | 11.72 |
| Calendar positive / mint 18% over Ink | 8.15 | 8.15 |
| Calendar negative / coral 18% over Ink | 5.45 | 5.45 |
| Calendar count / violet 35% over Ink | 5.01 | 5.01 |
| Side badge loss / coral 16% over SurfaceHigh | 4.62 | 12.10 |
| Chart loss label 85% / SurfaceHigh | 4.43 | 5.70 |
| Google sign-in text / white | 16.48 | 16.48 |
| On secondary container | 9.75 | 9.75 |
| On tertiary container | 10.82 | 10.82 |
| On error container | 12.43 | 12.43 |

## Limits

These calculations do not enumerate all runtime combinations: Material defaults, transient animations, dynamic alpha, gradients over varying parents, screenshots and custom chart colors require rendered inspection. Disabled Material components outside the shared buttons and narrow calendar touch targets also require review. No screen, device, font-scale or accessibility-service checks are implied by these calculations.
