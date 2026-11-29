# Pocket Viewfinder design system

## Colour and type

Field is the page. Panel supports one featured reading or a related group of controls. Ink carries money and primary text. Muted ink carries labels and supporting text. Registration means current point of inspection and covers at most 5% of the interface. Exception marks an invalid value or a destructive decision. Positive states have their own colour and a readable confirmation. Interactive outlines and selected markers are distinct from decorative panel edges. Light and dark use separately authored palettes.

IBM Plex Mono carries amounts, dates and axis labels. Barlow Semi Condensed carries editorial headings and interface copy. Use the following roles in sp. Money display 42/48, money headline 34/40, money secondary 26/32, screen title 34/39, section title 25/30, row title 18/23, body 17/23, supporting 15/21, action 16/21, label 14/18, data 14/19, axis 12/16. Money uses tabular lining figures. Use the display fallback style at compact widths and preserve an accessible exact value.

## Shape, density, and graphics

A 24dp cut panel holds featured readings. A rounded 20dp surface holds fields and sheets. Capsules and circles identify operable controls. The layout uses a 20dp compact gutter, 12dp standard grouping gap, 24dp between sections and a 48dp minimum touch target. Use field/panel separation with no tonal elevation or default shadow. Charts use a defined baseline and a point readout. Category hue is accompanied by a category-specific 24dp glyph and label. Navigation icons share a 24-unit grid and 2-unit stroke. Material utility icons may be used for standard back, close, overflow and other platform affordances.

## Motion

| Trigger | Property | Curve | Duration | Intent |
| --- | --- | --- | --- | --- |
| Press or release | Control scale and fill | Firm/settle | 80ms | Immediate tactile acknowledgement |
| Home entrance | Readout, meter and first visible rows | Arrive | 280ms + 28ms between steps | Establish what to read first |
| Money changes | Readout interpolation | Settle | 460ms | Show the change without overshoot |
| Budget or chart data changes | Stems grow from baseline | Arrive | 280ms + 28ms stagger, capped at six steps | Show how each value relates to the axis |
| Tap another compartment | Selected mark and plot region | Firm | 200ms | Keep the report anchored |
| Open Camera | Registration frame expands into viewfinder | Arrive | 280ms | Look through the capture aperture |
| Open Detail | Bounds of focused expense or fallback | Arrive | 280ms | Keep continuity with the selected expense |
| Open a sheet | Vertical offset and scrim | Arrive | 280ms | Keep the parent context visible |
| Review draft ready | Registration sweep and field settle | Settle | 460ms | Hand off from capture to verification |
| Save or delete | Confirmation or departing content | Settle/depart | 200–280ms | Acknowledge the completed action |

Check system animator state before non-essential motion and render the settled state when disabled. Keep transitions, haptics, and accessibility announcements independent of transaction writes.

### Do

- Make the monthly amount the strongest item on Home.
- Pair the selected chart point with an exact amount and a readable label.
- Use a capsule with an explicit label for an action that changes data.

### Avoid

- Filling a panel with the registration colour.
- Putting a small monetary figure in the same style as supporting prose.
- Making charts, category distinctions or save outcomes depend on colour or animation alone.
