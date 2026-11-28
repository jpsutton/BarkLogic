# Art

`noto-emoji-dog-face.svg` is the dog face (U+1F436) from [Noto Emoji](https://github.com/googlefonts/noto-emoji)
by Google, `2D/svg/emoji_u1f436.svg`, used under the Apache License 2.0. The license notice and text ship in
`app/src/main/assets/licenses/`.

The board draws `app/src/main/res/drawable-nodpi/dog.png`, made from that SVG by rendering it at 384 px wide and
cropping the empty margin (a modified form of the original artwork):

```bash
rsvg-convert -w 384 -h 384 art/noto-emoji-dog-face.svg -o /tmp/dog.png
# then crop to the bounding box of the non-transparent pixels and save as dog.png
```
