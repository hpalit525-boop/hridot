import os, threading
import tkinter as tk
import yt_dlp
import imageio_ffmpeg

FOLDER = os.path.join(os.path.expanduser("~"), "Downloads")
BG, CARD, TEXT, MUTED, ACCENT, PINK = "#12141f", "#1e2133", "#f2f3ff", "#9a9fc0", "#6c5ce7", "#fd5da8"
FONT = "Nirmala UI"
state = {"busy": False, "percent": 0.0, "text": "লিংক দিয়ে শুরু করুন", "tick": 0}

def hook(d):
    if d["status"] == "downloading":
        total = d.get("total_bytes") or d.get("total_bytes_estimate")
        if total:
            state["percent"] = min(d.get("downloaded_bytes", 0) / total, 1)
        state["text"] = f"ডাউনলোড হচ্ছে… {int(state['percent'] * 100)}%"
    elif d["status"] == "finished":
        state["text"] = "ফাইল প্রস্তুত করা হচ্ছে…"

def work(url, choice):
    opts = {"noplaylist": True, "quiet": True, "no_warnings": True, "noprogress": True,
            "progress_hooks": [hook], "ffmpeg_location": imageio_ffmpeg.get_ffmpeg_exe(),
            "outtmpl": os.path.join(FOLDER, f"%(title).60s [%(id)s] {choice}.%(ext)s")}
    if choice == "audio":
        opts["format"] = "bestaudio/best"
        opts["postprocessors"] = [{"key": "FFmpegExtractAudio", "preferredcodec": "mp3",
                                   "preferredquality": "192"}]
    else:
        opts["format"] = "bv*+ba/b"
        opts["format_sort"] = [f"res:{choice}", "vcodec:h264", "acodec:aac"]
        opts["merge_output_format"] = "mp4"
    try:
        with yt_dlp.YoutubeDL(opts) as y:
            y.download([url])
        state.update(percent=1.0, text="✓ Downloads ফোল্ডারে সেভ হয়েছে")
    except Exception as e:
        state.update(percent=0.0, text=f"ডাউনলোড হয়নি: {str(e)[:160]}")
    state["busy"] = False

def start():
    url = entry.get().strip()
    if state["busy"]:
        return
    if not url.startswith("http"):
        state["text"] = "সঠিক লিংক দিন"
        return
    state.update(busy=True, percent=0.0, text="ভিডিও খোঁজা হচ্ছে…")
    threading.Thread(target=work, args=(url, quality.get()), daemon=True).start()

def paste():
    try:
        entry.delete(0, "end")
        entry.insert(0, root.clipboard_get().strip())
    except tk.TclError:
        state["text"] = "ক্লিপবোর্ডে কোনো লিংক নেই"

def blend(a, b, t):
    pairs = [(int(a[i:i+2], 16), int(b[i:i+2], 16)) for i in (1, 3, 5)]
    return "#" + "".join(f"{int(x + (y - x) * t):02x}" for x, y in pairs)

def gradient(canvas, width, height, shift):
    for x in range(0, int(width), 4):
        t = ((x + shift) % 400) / 200
        canvas.create_rectangle(x, 0, min(x + 4, width), height, width=0,
                                fill=blend(ACCENT, PINK, t if t <= 1 else 2 - t))

def animate():
    state["tick"] += 6
    top.delete("all")
    gradient(top, top.winfo_width(), 6, state["tick"])
    bar.delete("all")
    width = bar.winfo_width()
    if state["percent"] > 0:
        gradient(bar, width * state["percent"], 14, -state["tick"] * 2)
    elif state["busy"]:
        x = (state["tick"] * 3) % (width + 120) - 120
        bar.create_rectangle(x, 0, x + 120, 14, fill=PINK, width=0)
    status.config(text=state["text"])
    button.config(text="অপেক্ষা করুন…" if state["busy"] else "⬇  ডাউনলোড করুন",
                  bg=CARD if state["busy"] else ACCENT)
    root.after(40, animate)

def make_button(parent, text, command, size=11, bg=CARD):
    b = tk.Button(parent, text=text, command=command, font=(FONT, size), bg=bg, fg=TEXT,
                  activebackground=PINK, activeforeground=TEXT, relief="flat", cursor="hand2", padx=14, pady=4)
    return b

root = tk.Tk()
root.title("Namao - ভিডিও ডাউনলোডার")
root.geometry("660x470")
root.minsize(620, 470)
root.configure(bg=BG)
top = tk.Canvas(root, height=6, bg=BG, highlightthickness=0)
top.pack(fill="x")
tk.Label(root, text="Namao", font=("Segoe UI", 28, "bold"), bg=BG, fg=TEXT).pack(pady=(18, 0))
tk.Label(root, text="লিংক দিন, ভিডিও নামান", font=(FONT, 12), bg=BG, fg=MUTED).pack()

row = tk.Frame(root, bg=BG)
row.pack(fill="x", padx=32, pady=18)
entry = tk.Entry(row, font=("Segoe UI", 12), bg=CARD, fg=TEXT, insertbackground=TEXT,
                 relief="flat", highlightthickness=2, highlightbackground=CARD, highlightcolor=ACCENT)
entry.pack(side="left", fill="x", expand=True, ipady=9)
make_button(row, "পেস্ট", paste).pack(side="left", padx=(8, 0), fill="y")

choices = tk.Frame(root, bg=BG)
choices.pack()
quality = tk.StringVar(value="1080")
for label, value in [("4K", "2160"), ("1080p", "1080"), ("720p", "720"), ("480p", "480"), ("MP3 অডিও", "audio")]:
    tk.Radiobutton(choices, text=label, value=value, variable=quality, indicatoron=False,
                   font=(FONT, 11), bg=CARD, fg=TEXT, selectcolor=ACCENT, activebackground=PINK,
                   activeforeground=TEXT, relief="flat", borderwidth=0, cursor="hand2",
                   padx=16, pady=6).pack(side="left", padx=4)

button = make_button(root, "", start, 14, ACCENT)
button.pack(fill="x", padx=32, pady=18)
bar = tk.Canvas(root, height=14, bg=CARD, highlightthickness=0)
bar.pack(fill="x", padx=32)
status = tk.Label(root, font=(FONT, 11), bg=BG, fg=TEXT, wraplength=580)
status.pack(pady=10)
make_button(root, "Downloads ফোল্ডার খুলুন", lambda: os.startfile(FOLDER), 10).pack()
entry.bind("<Return>", lambda e: start())
animate()
root.mainloop()
