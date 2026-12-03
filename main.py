
import os
import shutil
import sqlite3
from datetime import datetime

from kivy.app import App
from kivy.clock import Clock
from kivy.core.window import Window
from kivy.core.text import LabelBase
from kivy.metrics import dp
from kivy.graphics import Color, RoundedRectangle
from kivy.uix.boxlayout import BoxLayout
from kivy.uix.gridlayout import GridLayout
from kivy.uix.label import Label
from kivy.uix.button import Button
from kivy.uix.scrollview import ScrollView
from kivy.uix.image import Image
from kivy.uix.widget import Widget

from plyer import filechooser

try:
    import arabic_reshaper
    from bidi.algorithm import get_display
    RTL_READY = True
except Exception:
    RTL_READY = False

Window.clearcolor = (0.035, 0.045, 0.075, 1)
LabelBase.register(name="PersianFont", fn_regular="PersianFont.ttf")

BG = (0.035, 0.045, 0.075, 1)
PANEL = (0.075, 0.09, 0.14, 1)
PANEL2 = (0.10, 0.12, 0.19, 1)
ACCENT = (0.75, 0.55, 0.98, 1)
WHITE = (0.95, 0.96, 1, 1)
MUTED = (0.66, 0.69, 0.78, 1)


def fa(text):
    text = str(text)
    if RTL_READY:
        try:
            return get_display(arabic_reshaper.reshape(text))
        except Exception:
            return text
    return text


class Panel(BoxLayout):
    def __init__(self, **kwargs):
        super().__init__(**kwargs)
        self.padding = dp(14)
        with self.canvas.before:
            Color(*PANEL)
            self.bg = RoundedRectangle(pos=self.pos, size=self.size, radius=[dp(18)])
        self.bind(pos=self._sync, size=self._sync)

    def _sync(self, *args):
        self.bg.pos = self.pos
        self.bg.size = self.size


class StyleAIApp(App):
    def build(self):
        self.title = "Style AI"
        self.data_dir = self.user_data_dir
        self.photos_dir = os.path.join(self.data_dir, "wardrobe_photos")
        os.makedirs(self.photos_dir, exist_ok=True)
        self.db_path = os.path.join(self.data_dir, "style_ai.db")
        self.init_db()

        root = BoxLayout(orientation="vertical", padding=[dp(14), dp(12)],
                         spacing=dp(10))

        header = BoxLayout(size_hint_y=None, height=dp(62), spacing=dp(8))
        title_box = BoxLayout(orientation="vertical")
        title_box.add_widget(self.label("استایل من", 24, WHITE, True))
        title_box.add_widget(self.label("دستیار هوشمند کمد لباس", 12, MUTED))
        header.add_widget(title_box)
        header.add_widget(Widget())
        root.add_widget(header)

        self.status = self.label("کمد لباس تو آماده است", 12, MUTED)
        root.add_widget(self.status)

        self.add_button = self.make_button("＋  افزودن لباس به کمد", ACCENT,
                                           (0.08, 0.07, 0.12, 1), 52)
        self.add_button.bind(on_release=self.choose_photo)
        root.add_widget(self.add_button)

        self.count_label = self.label("", 14, WHITE, True)
        root.add_widget(self.count_label)

        self.scroll = ScrollView(do_scroll_x=False)
        self.grid = GridLayout(cols=2, spacing=dp(10), padding=[0, dp(4)],
                               size_hint_y=None)
        self.grid.bind(minimum_height=self.grid.setter("height"))
        self.scroll.add_widget(self.grid)
        root.add_widget(self.scroll)

        footer = Panel(size_hint_y=None, height=dp(64), spacing=dp(8))
        footer.add_widget(self.label("کمد من     |     پیشنهاد استایل     |     تنظیمات", 12, WHITE))
        root.add_widget(footer)

        self.refresh_items()
        return root

    def label(self, text, size=14, color=WHITE, bold=False):
        lbl = Label(text=fa(text), font_name="PersianFont",
                    font_size=dp(size), color=color, bold=bold,
                    halign="right", valign="middle")
        lbl.bind(size=lambda obj, val: setattr(obj, "text_size", val))
        return lbl

    def make_button(self, text, bg, fg, height):
        btn = Button(text=fa(text), font_name="PersianFont",
                     font_size=dp(15), bold=True,
                     size_hint_y=None, height=dp(height),
                     background_normal="", background_down="",
                     background_color=bg, color=fg)
        return btn

    def init_db(self):
        with sqlite3.connect(self.db_path) as db:
            db.execute("""
                CREATE TABLE IF NOT EXISTS clothes (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    image_path TEXT NOT NULL,
                    category TEXT DEFAULT 'دسته‌بندی نشده',
                    color TEXT DEFAULT 'نامشخص',
                    created_at TEXT NOT NULL
                )
            """)

    def choose_photo(self, *args):
        self.status.text = fa("در حال باز کردن گالری...")
        try:
            filechooser.open_file(on_selection=self.photo_selected,
                                  filters=["*.png", "*.jpg", "*.jpeg", "*.webp"])
        except Exception as exc:
            self.status.text = fa("باز کردن گالری ناموفق بود: " + str(exc)[:70])

    def photo_selected(self, selection):
        if not selection:
            self.status.text = fa("عکسی انتخاب نشد")
            return
        source = selection[0]
        if not os.path.isfile(source):
            self.status.text = fa("مسیر عکس قابل دسترسی نیست")
            return
        ext = os.path.splitext(source)[1].lower() or ".jpg"
        filename = datetime.now().strftime("%Y%m%d_%H%M%S_%f") + ext
        destination = os.path.join(self.photos_dir, filename)
        try:
            shutil.copy2(source, destination)
            with sqlite3.connect(self.db_path) as db:
                db.execute(
                    "INSERT INTO clothes(image_path, created_at) VALUES (?, ?)",
                    (destination, datetime.now().isoformat())
                )
            Clock.schedule_once(lambda dt: self.refresh_items(), 0)
        except Exception as exc:
            Clock.schedule_once(
                lambda dt: setattr(self.status, "text",
                                    fa("ذخیره عکس انجام نشد: " + str(exc)[:60])), 0
            )

    def refresh_items(self):
        self.grid.clear_widgets()
        with sqlite3.connect(self.db_path) as db:
            rows = db.execute(
                "SELECT id, image_path, category, color FROM clothes ORDER BY id DESC"
            ).fetchall()

        self.count_label.text = fa(f"لباس‌های ثبت‌شده: {len(rows)}")
        if not rows:
            empty = Panel(orientation="vertical", size_hint_y=None,
                          height=dp(180))
            empty.add_widget(self.label("هنوز لباسی اضافه نکرده‌ای", 17, WHITE, True))
            empty.add_widget(self.label("از دکمه بالا عکس اولین لباس را انتخاب کن", 12, MUTED))
            self.grid.add_widget(empty)
            return

        for item_id, image_path, category, color in rows:
            card = Panel(orientation="vertical", size_hint_y=None,
                         height=dp(205), spacing=dp(6))
            if os.path.exists(image_path):
                card.add_widget(Image(source=image_path, allow_stretch=True,
                                      keep_ratio=True))
            card.add_widget(self.label(category, 13, WHITE, True))
            card.add_widget(self.label(color, 11, MUTED))
            delete_btn = self.make_button("حذف", (0.42, 0.15, 0.22, 1), WHITE, 34)
            delete_btn.bind(on_release=lambda btn, iid=item_id: self.delete_item(iid))
            card.add_widget(delete_btn)
            self.grid.add_widget(card)

    def delete_item(self, item_id):
        with sqlite3.connect(self.db_path) as db:
            row = db.execute("SELECT image_path FROM clothes WHERE id=?",
                             (item_id,)).fetchone()
            db.execute("DELETE FROM clothes WHERE id=?", (item_id,))
        if row and os.path.exists(row[0]):
            try:
                os.remove(row[0])
            except OSError:
                pass
        self.refresh_items()


if __name__ == "__main__":
    StyleAIApp().run()
