# Postcards

A hand-drawn postcard maker by RT.Animation. Decorate a paper card with polaroids, sticky notes and doodle stickers, seal it in an envelope, and keep it in your mailbox.

## Features (Stage 1)
- Drag, pinch to resize, and twist to rotate anything on the card
- Double-tap to lock an item in place; Lock all / Unlock all
- Polaroids: replace photo, drag to reframe, zoom, 8 filters
- Layers: to front, forward, backward, to back
- Freehand pen: 6 colors, 3 sizes, undo line, erase all
- Note fonts (Neat, Script, Doodle, Marker), text sizes and ink colors
- Washi tape in 6 patterns; 20 illustrated stickers
- Illustrated paper (ruled, kraft, pink dots, airmail, watercolor, mint grid, Valentine), wax seals and stamps
- Paper styles and colors (incl. kraft and lilac), undo, autosaved draft
- Save any card as a 1080x1350 PNG (share, download or press-and-hold)
- Seal animation, mailbox, envelope-opening animation
- Installable on Android and iPhone (Add to Home Screen), works offline

## Extras
- **Open-on dates**: pick a date when sending; the recipient sees a sealed envelope with a countdown until then.
- **Voice notes**: record up to 20 s; shows as a cassette sticker that plays when tapped.
- **Templates**: Birthday, Valentine, Christmas, Guyana, Thinking of you.
- **Birthday, Thank you, Get well, Travel sets**: 16 stickers + 4 papers each, plus seals, stamps, envelopes and templates.
- **Christmas set**: 20 stickers, 4 papers, 3 wax seals, 2 stamps, red snowflake envelope.

- **Backup**: optional Google sign-in syncs the mailbox across devices (Firestore `users/{uid}/box`).
- **Opened receipts**: sender sees when the card was opened (Firestore `opened/{id}`).
- **Envelope**: 7 colors and a handwritten note on the front.
- **Just text**: write straight on the card (sticky-note style off), up to XL.
- **Opening effects**: confetti, hearts, snow, sparkles or a developing polaroid when the card is opened.
- **First-run tips**, re-openable from the ⋯ menu.
- Not indexed by search engines (`noindex`).

## Stage 2: send by link
Seal a card, tap **Get send link**, and text/DM the link. Opening it plays the envelope animation and saves the card to the recipient's mailbox. No accounts needed.

Runs on Firebase's free Spark plan: Anonymous Auth + Cloud Firestore (photos are compressed and stored inside the card document, so no Cloud Storage or billing). Setup:
1. Paste the web app config into `firebase-config.js`.
2. Publish `firestore.rules` in the Firestore console.

## Run locally
Open `index.html` in a browser, or serve the folder: `npx serve .`
