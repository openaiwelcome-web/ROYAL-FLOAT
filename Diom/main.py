cd ~/Diom
cat > main.py <<'PY'
from kivy.app import App
from kivy.uix.widget import Widget
from kivy.graphics import Color, Rectangle, Mesh, RoundedRectangle

PATH = """
1226 237 830 237 827 234 821 237 821 285 814 289
771 290 771 624 766 629 724 629 721 632 721 677
716 682 646 682 643 688 641 735 571 735 568 738
568 782 565 786 522 787 518 790 518 835 514 840
423 840 419 836 419 791 415 787 374 788 369 783
369 741 363 735 321 735 316 730 316 632 313 629
271 629 264 635 264 941 271 948 315 950 314 994
321 1001 365 1003 364 1047 368 1051 410 1051
417 1055 417 1103 462 1105 465 1109 465 1151
469 1157 514 1157 517 1160 518 1365 524 1368
616 1368 619 1365 619 1334 622 1331 619 1314
574 1313 569 1308 569 1267 574 1262 616 1262
619 1259 619 1217 622 1211 667 1209 672 1204
672 1162 676 1157 717 1157 721 1162 721 1206
730 1210 766 1209 771 1214 771 1365 774 1368
869 1368 873 1364 873 1314 827 1313 823 1309
823 1108 827 1104 869 1104 873 1100 875 1053
923 1050 923 983 930 973 967 975 973 972
973 794 978 789 1019 789 1021 836 1025 842
1073 842 1076 836 1076 741 1073 735 978 735
973 730 973 635 977 631 1172 631 1176 627
1176 579 1173 576 1028 576 1023 572 1023 532
1027 528 1272 528 1279 521 1279 296 1275 289
1233 289 1226 285
"""

class Dinosaur(Widget):

    def __init__(self, **kwargs):
        super().__init__(**kwargs)
        self.bind(pos=self.draw, size=self.draw)
        self.draw()

    def draw(self, *args):
        self.canvas.clear()

        scale = min(self.width, self.height) / 1536
        ox = self.x + (self.width - 1536 * scale) / 2
        oy = self.y + (self.height - 1536 * scale) / 2

        values = [float(v) for v in PATH.split()]
        points = []

        for i in range(0, len(values), 2):
            px, py = values[i], values[i + 1]
            points.extend([
                ox + px * scale,
                oy + (1536 - py) * scale
            ])

        with self.canvas:
            Color(1, 1, 1, 1)
            Rectangle(pos=self.pos, size=self.size)

            Color(0, 0, 0, 1)
            Mesh(
                vertices=points,
                indices=list(range(len(values) // 2)),
                mode='triangle_fan'
            )

            # Exact leg mask cutouts
            Color(1, 1, 1, 1)

            for x, y, w, h in [
                (466, 1156, 238, 215),
                (706, 1158, 249, 224)
            ]:
                Rectangle(
                    pos=(ox + x * scale,
                         oy + (1536 - y - h) * scale),
                    size=(w * scale, h * scale)
                )

            # Exact white eye
            RoundedRectangle(
                pos=(ox + 874 * scale,
                     oy + (1536 - 367) * scale),
                size=(47 * scale, 51 * scale),
                radius=[4 * scale]
            )


class DiomApp(App):

    def build(self):
        self.title = "Diom"
        return Dinosaur()


if __name__ == "__main__":
    DiomApp().run()
PY

ls -lh main.py
