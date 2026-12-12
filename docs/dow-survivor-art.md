# Dead of Winter survivor portraits

Drop your own card scans into `app/src/main/res/drawable-nodpi/` using these exact names.
The game uses them automatically in the roster, board standees and detail sheet; any id without
an image keeps the generated heraldic medallion. Nothing copyrighted is bundled with the app.

Recommended: square-ish crop of the portrait, 256-512 px, JPG.

| File |
|---|
| `img_dow_survivor_alexis_grey.jpg` |
| `img_dow_survivor_alfonso_ortega.jpg` |
| `img_dow_survivor_andrew_evans.jpg` |
| `img_dow_survivor_anita_wallace.jpg` |
| `img_dow_survivor_annaleigh_chan.jpg` |
| `img_dow_survivor_arthur_thurston.jpg` |
| `img_dow_survivor_ashley_ross.jpg` |
| `img_dow_survivor_atticus_sanders.jpg` |
| `img_dow_survivor_bernadette_wilson.jpg` |
| `img_dow_survivor_bev_russell.jpg` |
| `img_dow_survivor_blue.jpg` |
| `img_dow_survivor_brandon_kane.jpg` |
| `img_dow_survivor_brian_lee.jpg` |
| `img_dow_survivor_buddy_davis.jpg` |
| `img_dow_survivor_carla_thompson.jpg` |
| `img_dow_survivor_charlotte_ross.jpg` |
| `img_dow_survivor_chloe_larousse.jpg` |
| `img_dow_survivor_cole_winters.jpg` |
| `img_dow_survivor_danica_walker.jpg` |
| `img_dow_survivor_daniel_smith.jpg` |
| `img_dow_survivor_david_garcia.jpg` |
| `img_dow_survivor_derek_yoshida.jpg` |
| `img_dow_survivor_edward_white.jpg` |
| `img_dow_survivor_elijah_jordan.jpg` |
| `img_dow_survivor_emma_han.jpg` |
| `img_dow_survivor_enforcer_the.jpg` |
| `img_dow_survivor_eric_parker.jpg` |
| `img_dow_survivor_father_fitzpatrick.jpg` |
| `img_dow_survivor_fatima_maktabi_rhodes.jpg` |
| `img_dow_survivor_felicia_day.jpg` |
| `img_dow_survivor_fernanda_suarez.jpg` |
| `img_dow_survivor_forest_plum.jpg` |
| `img_dow_survivor_gabriel_diaz.jpg` |
| `img_dow_survivor_george_coleman.jpg` |
| `img_dow_survivor_gia_najjar.jpg` |
| `img_dow_survivor_giggles.jpg` |
| `img_dow_survivor_gray_beard.jpg` |
| `img_dow_survivor_harman_brooks.jpg` |
| `img_dow_survivor_hawk_wheeler.jpg` |
| `img_dow_survivor_honiahaka.jpg` |
| `img_dow_survivor_huang_fen.jpg` |
| `img_dow_survivor_hugo_valentine.jpg` |
| `img_dow_survivor_james_meyers.jpg` |
| `img_dow_survivor_jamie_gilmour.jpg` |
| `img_dow_survivor_janet_taylor.jpg` |
| `img_dow_survivor_jenny_clark.jpg` |
| `img_dow_survivor_john_price.jpg` |
| `img_dow_survivor_kd_james.jpg` |
| `img_dow_survivor_kevin_jackson.jpg` |
| `img_dow_survivor_kodiak_colby.jpg` |
| `img_dow_survivor_kumar_sen.jpg` |
| `img_dow_survivor_lily_mae.jpg` |
| `img_dow_survivor_loretta_clay.jpg` |
| `img_dow_survivor_marcus_johnson.jpg` |
| `img_dow_survivor_maria_lopez.jpg` |
| `img_dow_survivor_melissa_gupta.jpg` |
| `img_dow_survivor_meryl_wolfe.jpg` |
| `img_dow_survivor_mike_cho.jpg` |
| `img_dow_survivor_nadia_rivers.jpg` |
| `img_dow_survivor_olivia_brown.jpg` |
| `img_dow_survivor_oscar_rios.jpg` |
| `img_dow_survivor_rich_sommer.jpg` |
| `img_dow_survivor_roberta_plum.jpg` |
| `img_dow_survivor_rocco_bellini.jpg` |
| `img_dow_survivor_rod_miller.jpg` |
| `img_dow_survivor_rodney_smith.jpg` |
| `img_dow_survivor_rohan_patil.jpg` |
| `img_dow_survivor_rosa_rodriguez.jpg` |
| `img_dow_survivor_ruckus_burley.jpg` |
| `img_dow_survivor_scott_wheeler.jpg` |
| `img_dow_survivor_sophie_robinson.jpg` |
| `img_dow_survivor_sparky.jpg` |
| `img_dow_survivor_talia_jones.jpg` |
| `img_dow_survivor_thomas_heart.jpg` |

## Importing photos

```bash
python3 tools/import_survivor_art.py ~/pictures/dow-survivors --focus top
```

Photos must be named `<survivor_id>.jpg` (or `img_dow_survivor_<id>.jpg`). The script
centre-crops to a square, resizes to 512 px and writes the drawables above. Use
`--focus top` when faces sit high in the frame. Rebuild and the game uses them
everywhere: roster, board standees, rivals sheet and survivor detail sheet.
