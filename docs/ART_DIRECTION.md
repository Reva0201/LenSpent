# LensSpent art direction

Draft for approval.

**LensSpent looks like a pocket camera that tells you, in one clear readout, how much money you have left this month.** Pocket Viewfinder is the direction. A student checking the month at night should see a stable Rupiah figure before anything else, then have Scan within thumb reach. Dark mode uses a smoked blue-green field and near-white ink. Light mode uses independently chosen cold glass colours and deep ink. A small mint registration mark follows the current point of inspection from the budget meter to the camera guides to the verified receipt. The same gesture ties the interface together while the ledger and receipts remain local by default.

## Three directions

### Pocket Viewfinder · chosen

**Thesis.** Treat a monthly budget like the one large readout on a compact camera, with sparse controls, a clear subject and an optical frame that follows a receipt through capture and review.

**Six-colour palette.** Field `#101818`, panel `#1C2A29`, ink `#EDF4F1`, secondary ink `#A8BFBB`, registration `#72F1DB`, exception `#FFAAA1`.

**Typeface candidates.** Barlow Semi Condensed for headings and interface text. IBM Plex Mono for money, dates and axes. The money display uses the mono face as well as the data rows.

**Signature interaction.** Four camera brackets converge on the receipt preview. One brief registration sweep passes through the image, then the extracted amount and merchant settle into aligned positions beside the preview on wide screens or directly below it on compact screens. The sweep marks the transition into human review. The final state and field attention cues stay readable at zero animator duration.

- Keep the subject dominant and place the frequent camera controls near the bottom edge. [Halide Mark II screens, Refero](https://refero.design/apps/27)
- Carry four detached corners across capture and review. Give the corners a blunt 45° profile and remove the HUD's surrounding grid and technical labels. [Pixflow Camera Viewfinder, Dribbble](https://dribbble.com/shots/26906931-Camera-Viewfinder)
- Give the shutter a distinct shape and make adjacent controls easy to identify by sight and touch. [Teenage Engineering OP-1 hardware overview](https://teenage.engineering/guides/op-1/original/hardware-overview)
- Use a dark optical opening and a visible surrounding shell to separate live imagery from controls. [Polaroid SX-70 object photography, Science Museum Group](https://collection.sciencemuseumgroup.org.uk/objects/co8406280/polaroid-sx-70-camera)
- Use one scan sweep and settle immediately into the editable draft. [Scan document motion study, LottieFiles](https://lottiefiles.com/free-animation/flow-3-animation-lJjBqZeiJK)

### Night Transit

**Thesis.** Treat spending as a journey through the month, with bold station-like labels, decisive interval markers and interchange symbols for categories.

**Six-colour palette.** Field `#101523`, panel `#222D43`, ink `#F1F4FF`, secondary ink `#B7C6DC`, signal `#FF8A73`, exception `#FFD0DC`.

**Typeface candidates.** Archivo Narrow and Atkinson Hyperlegible Next.

**Signature interaction.** A position indicator moves between labelled spending periods and snaps to the selected interval.

- Use consistent geometry so pictograms remain legible as a family. [Otl Aicher: München 1972, SFMOMA](https://www.sfmoma.org/exhibition/otl-aicher/)
- Let size and alignment drive reading order. [Signage and Way Finding collection, Are.na](https://www.are.na/marine-renaudineau-goukrodz0vi/signage-way-finding-tgsodz0drbu)
- Use interval and scale to carry visual rhythm. [Josef Müller-Brockmann's Beethoven poster, Cosmos](https://www.cosmos.so/e/69826640)
- Let motion mark the handoff between two clearly framed pieces of information. [The Boat, Awwwards](https://www.awwwards.com/sites/the-boat)

### Moulded Audio

**Thesis.** Build a tactile, shadowless pocket player with broad moulded surfaces and controls that settle like physical buttons.

**Six-colour palette.** Field `#20242D`, panel `#303A47`, ink `#F2F6F7`, secondary ink `#AFC1CD`, signal `#88D6FF`, exception `#FF9C9C`.

**Typeface candidates.** Chivo and Space Mono.

**Signature interaction.** A soft shutter press springs back and reveals the captured image in a recessed window.

- Put a single prominent control among smaller controls with a clear hierarchy. [Braun T3 pocket radio, MoMA](https://www.moma.org/collection/works/4134)
- Pair the firm shell with a rounded opening and inset controls. [SONY DESIGN product studies, Behance](https://www.behance.net/gallery/118673931/SONY-DESIGN)
- Use portable scale and a restrained control cluster. [Throwback Walkman, Sony Design](https://www.sony.com/en/SonyInfo/design/bside/01_throwback_walkman/)
- Explore a small, bounded settling motion for surfaces that change. [Motion Poster, Dzhorov Design](https://dzhorovdesign.com/work/motion-poster)

## Decision and rules

Night Transit lost because checkpoint imagery adds a sense of progress through a fixed itinerary. The date matters, but the figure the student needs first is available money. Moulded Audio lost because large control wells consume vertical space on a compact phone, and soft depth makes flat data controls harder to distinguish on a low-contrast display. Pocket Viewfinder gives the month one obvious focal point and makes the step from camera to draft feel like the same action.

**Adjectives.** Quiet, precise, legible, tactile, compact, direct.

**Anti-adjectives.** Ornate, nostalgic, glossy, bouncy, crowded, clinical.

Five elements that should identify a LensSpent screenshot:

1. **A stable Rupiah readout.** A high-contrast mono amount leads Home, Detail and Review. Home shows the month-to-date figure when there is no budget and uses a plain-language status when the budget is reached or exceeded.
2. **Four registration corners.** The same 45° corner geometry appears on the Home readout, viewfinder, receipt preview and app icon. Each destination uses the device of the frame sparingly enough to keep the content clear.
3. **A straight budget scale with one mint cursor.** Spent amount fills a neutral track, a labelled limit anchors the scale, and the cursor identifies the value in focus. The chart language uses the same baseline and marker.
4. **An oversized circular Scan control in a compact thumb dock.** Manual entry remains a separate labelled action. The camera repeats the circle as a shutter with a short, firm press.
5. **Custom category symbols with readable names.** Nine shapes share a 24dp grid and a uniform stroke. Colour reinforces the symbol, with a high-contrast glyph or boundary carrying the identity on both themes.

The accent means **the current point of inspection**. Keep it on the active marker or focus outline and at or below 5% of the visible UI area. Use neutral ink for money and routine confirmations. Pair the exception colour with words and an explicit symbol. Separate flush surfaces with lightness and space, using clipped panels for featured readings and capsules/circles for operable controls. Use a dense feed with comfortable touch targets and no decorative texture or glow.

### Light theme and draft contrast

The light starting palette is field `#EAF4F5`, panel `#DCECED`, ink `#102725`, secondary ink `#425E61`, registration `#006658`, exception `#A33734`. Light loses some of the optical depth around the preview. Its darker registration mark keeps that cue legible.

Calculated from the draft sRGB colours, money ink is **16.13:1** on the dark field and **13.32:1** on its panel. It is **14.01:1** on the light field and **12.89:1** on its panel. Secondary ink on the panel is **7.67:1** dark and **5.74:1** light. Registration on the panel is **10.85:1** dark and **5.68:1** light. These calculations cover the specified solid pairs. Camera overlays, category overrides, controls, and other runtime states need their own checks. [WCAG contrast minimum](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html)

## Additional references

- Use Halide's momentary loupe as a timing reference for an affordance that appears only during inspection. [Halide Mark II announcement and recordings, Lux](https://www.lux.camera/pro-camera-action-introducing-halide-mark-ii/)
- Give available and selected camera actions a distinct silhouette as well as a colour change. [Behind the Design: Halide Mark II, Apple Developer](https://developer.apple.com/news/?id=x6bv1a36)
- Keep the primary capture action recognisable among nearby controls. [Using an SX-70, Polaroid](https://support.polaroid.com/hc/en-us/articles/360015377860-How-to-use-a-folding-SX-70-camera)
- Use a limited graphic vocabulary across motion, type and navigation. The Godly entry redirects, so the studio's original is the viewable reference. [BUTT STUDIO on Godly](https://godly.website/website/butt-studio-208) · [BUTT STUDIO original](https://butt-studio.com/)
- Give placement the job of grouping content, even when captions expand. [Studio Ongarato's Arup wayfinding, Are.na](https://www.are.na/block/5969338)
- Use a strong grid to keep asymmetric elements in relation at small widths. [Best Examples of Grid Systems poster, Cosmos](https://www.cosmos.so/e/192204566)
- Encode a time pattern in a repeated mark, then supply a baseline, labels, and exact inspection values in the app. [Climate Stripes digital artworks, University of Reading](https://collections.reading.ac.uk/art-collections/explore/online-exhibitions/climate-stripes/)
- Put a number next to the explanation a reader needs to interpret it. [Working with Data, The Pudding](https://pudding.cool/process/how-to-make-dope-shit-part-1/)
- Give frequent destinations consistent glyph and label positions. [1972 Munich Olympic Signage, People's Graphic Design Archive](https://peoplesgdarchive.org/item/12410/1972-muenich-olympic-signage)
- Reduce product detail to the few shapes that make an object recognisable. [Iconic Products Illustrations, Behance](https://www.behance.net/gallery/58992985/Iconic-Products-Illustrations?locale=en_US)
- Treat the busy state as a steady frame with a changing interior cue. Use a single bounded animation for LensSpent's loading skeleton. [Document Scan loader, LottieFiles](https://lottiefiles.com/free-animation/document-scan-loader-6GLRBZNkYA)
- Separate tactile controls from a large display field with proportion and material value. [Art of Noise: Design Amplified, SFMOMA](https://www.sfmoma.org/read/art-of-noise-design-amplified/)
- Keep compartment switches in a predictable location while content changes. [Revolut Spending Breakdown screen, Mobbin](https://mobbin.com/explore/screens/99a9c389-2fa4-4d55-8897-bea97ce4b9a5)
- Give spending status and recent activity clearly different roles on Home. [Copilot Money Dashboard](https://help.copilot.money/en/articles/10238054-dashboard-faq)
- Keep the total and its time window visible with the report. [Monarch Money Cash Flow](https://help.monarch.com/hc/en-us/articles/20504904768020-Cash-Flow)
- Make the available budget easy to distinguish from accumulated spend. [YNAB](https://www.ynab.com/)

Copilot Money, Monarch Money and YNAB inform interaction and information hierarchy. All LensSpent artwork will be original.

## Screen and asset decisions

- **Home and Trends.** Build the meter and dot-and-stem plots in Compose Canvas. Borrow rhythm from the Climate Stripes, then add a zero baseline, axis labels and selected readout. Put a wrapping four-way selector within thumb range. At larger scales, useful text and all four actions remain individually reachable.
- **Camera and Review.** Use the Pixflow bracket idea and the SX-70's separation of preview and shell. Draw new aperture geometry for LensSpent. Use a throttled on-device framing hint with a static guide when unavailable. Keep the shutter operable in either case. On Review, make the private image visible beside the amount where width permits. Mark blank or invalid fields with plain-language attention cues.
- **Onboarding and recovery illustrations.** Draw three small theme-tinted vectors with the same simplified silhouette approach as Iconic Products Illustrations. Welcome demonstrates an image entering the aperture. Empty and unavailable states use an open or interrupted frame with a useful next action. Setup visually sets the first monthly threshold while keeping the name and budget optional.
- **Detail, Add/Edit, Settings, AI.** Detail opens into one large expense readout. Add/Edit anchor the form around the inline amount and its live formatted value. Settings puts local storage and export in a dedicated data group with receipt bytes as its readout. AI makes the disclosure and current network status visible alongside the composer.
- **Icons and launcher.** Apply Aicher's consistent pictogram geometry to new category and navigation vectors. The launcher combines a solid aperture and a single registration notch. Supply an adaptive background, foreground and independently drawn monochrome silhouette.
- **Motion.** Settle the number and meter first, then the first visible Home rows. Use the one-sweep Review handoff described above, a short shutter press and a static final frame whenever system animations are off. Use Compose for these effects so they share timing and colour tokens with the rest of the app.
- **Typography and licences.** Use Barlow Semi Condensed and IBM Plex Mono from their OFL distributions. Verify the font files and equal digit advances in Android before accepting the type layer. [Barlow Semi Condensed licence](https://github.com/google/fonts/blob/main/ofl/barlowsemicondensed/OFL.txt) · [IBM Plex Mono licence](https://github.com/google/fonts/blob/main/ofl/ibmplexmono/OFL.txt)
