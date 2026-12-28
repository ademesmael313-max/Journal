"""Print reproducible WCAG sRGB contrast comparisons for Ledgerline's explicit text colors.

Compositing examples assume opaque Ink as the underlying calendar surface. This does not
inspect dynamic Material components, arbitrary screenshot pixels or all overlay combinations.
"""

def rgb(h):
    return tuple(int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))


def linear(v):
    return v / 12.92 if v <= 0.04045 else ((v + 0.055) / 1.055) ** 2.4


def luminance(c):
    return sum(linear(v) * weight for v, weight in zip(c, (0.2126, 0.7152, 0.0722)))


def contrast(a, b):
    x, y = sorted((luminance(a), luminance(b)))
    return (y + 0.05) / (x + 0.05)


def blend(fg, bg, alpha):
    return tuple(a * alpha + b * (1 - alpha) for a, b in zip(fg, bg))


surfaces = {
    'Ink': '07090E', 'InkElevated': '0A0E15', 'SurfaceLow': '0E131B',
    'Surface': '11161F', 'SurfaceHigh': '161D28', 'SurfaceHighest': '1C2431',
}
# (before, after); action text is changed from Signal to SignalSoft.
foregrounds = {
    'Primary text': ('EDF1F7', 'EDF1F7'),
    'Secondary text': ('93A0B4', '93A0B4'),
    'Muted text': ('66718A', '8491A5'),
    'Action text': ('7C5CFF', 'A48FFF'),
    'Profit': ('3DDC97', '3DDC97'),
    'Loss': ('FF5D73', 'FF5D73'),
    'Warning': ('FFB454', 'FFB454'),
    'White': ('FFFFFF', 'FFFFFF'),
}
print('# Contrast calculations\n')
print('WCAG relative luminance, sRGB. Cells are **before → after**, rounded to two decimals. '
      'This is a token matrix, not a rendered-screen audit; some combinations are not used. '
      'Gradients are bounded by their endpoints. Flat sections now inherit their parent background.\n')
print('| Text / background | ' + ' | '.join(surfaces) + ' |')
print('| --- | ' + ' | '.join(['---:'] * len(surfaces)) + ' |')
for name, (before, after) in foregrounds.items():
    ratios = [f'{contrast(rgb(before), rgb(bg)):.2f} → {contrast(rgb(after), rgb(bg)):.2f}' for bg in surfaces.values()]
    print(f'| {name} | ' + ' | '.join(ratios) + ' |')

ink = rgb('07090E')
surface_low = rgb('0E131B')
surface_high = rgb('161D28')
white = rgb('FFFFFF')
old_violet, violet, soft = rgb('7C5CFF'), rgb('5236D8'), rgb('A48FFF')
secondary = rgb('93A0B4')
loss = rgb('FF5D73')
profit = rgb('3DDC97')
old_muted, muted = rgb('66718A'), rgb('8491A5')
print('\n## Explicit button, selected and tinted examples\n')
print('| Pair / underlying surface | Before | After |')
print('| --- | ---: | ---: |')
examples = [
    ('Primary button white / violet', contrast(white, old_violet), contrast(white, violet)),
    ('Material primary content / primary', contrast(white, old_violet), contrast(ink, soft)),
    ('Disabled primary text / fill, over Ink', contrast(blend(white, blend(old_violet, ink, .35), .75), blend(old_violet, ink, .35)), contrast(secondary, surface_high)),
    ('Danger button loss / fill, over Ink', contrast(loss, blend(loss, ink, .14)), contrast(loss, rgb('3D1220'))),
    ('Selected segment white / violet 22% over SurfaceLow', contrast(white, blend(old_violet, surface_low, .22)), contrast(white, blend(old_violet, surface_low, .22))),
    ('Calendar selected loss / violet 35% over Ink', contrast(loss, blend(old_violet, ink, .35)), contrast(rgb('EDF1F7'), blend(old_violet, ink, .35))),
    ('Calendar selected flat result / violet 35% over Ink', contrast(old_muted, blend(old_violet, ink, .35)), contrast(rgb('EDF1F7'), blend(old_violet, ink, .35))),
    ('Calendar positive / mint 18% over Ink', contrast(profit, blend(profit, ink, .18)), contrast(profit, blend(profit, ink, .18))),
    ('Calendar negative / coral 18% over Ink', contrast(loss, blend(loss, ink, .18)), contrast(loss, blend(loss, ink, .18))),
    ('Calendar count / violet 35% over Ink', contrast(secondary, blend(old_violet, ink, .35)), contrast(secondary, blend(old_violet, ink, .35))),
    ('Side badge loss / coral 16% over SurfaceHigh', contrast(loss, blend(loss, surface_high, .16)), contrast(rgb('EDF1F7'), blend(loss, surface_high, .16))),
    ('Chart loss label 85% / SurfaceHigh', contrast(blend(loss, surface_high, .85), surface_high), contrast(loss, surface_high)),
    ('Google sign-in text / white', contrast(rgb('1F1F1F'), white), contrast(rgb('1F1F1F'), white)),
    ('On secondary container', contrast(rgb('B8F2FA'), rgb('123C44')), contrast(rgb('B8F2FA'), rgb('123C44'))),
    ('On tertiary container', contrast(rgb('FFE3B8'), rgb('3D2C0E')), contrast(rgb('FFE3B8'), rgb('3D2C0E'))),
    ('On error container', contrast(rgb('FFD9DE'), rgb('3D1220')), contrast(rgb('FFD9DE'), rgb('3D1220'))),
]
for name, before, after in examples:
    print(f'| {name} | {before:.2f} | {after:.2f} |')
print('\n## Limits\n')
print('These calculations do not enumerate all runtime combinations: Material defaults, transient '
      'animations, dynamic alpha, gradients over varying parents, screenshots and custom chart '
      'colors require rendered inspection. Disabled Material components outside the shared buttons '
      'and narrow calendar touch targets also require review. No screen, device, font-scale or '
      'accessibility-service checks are implied by these calculations.')
