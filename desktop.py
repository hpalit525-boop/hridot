import os, threading
import tkinter as tk
import yt_dlp

FOLDER = os.path.join(os.path.expanduser("~"), "Downloads")

def work(url):
    opts = {"format": "best[ext=mp4]/best", "noplaylist": True,
            "outtmpl": os.path.join(FOLDER, "%(title).60s [%(id)s].%(ext)s"),
            "quiet": True, "no_warnings": True, "noprogress": True}
    try:
        with yt_dlp.YoutubeDL(opts) as y:
            y.download([url])
        text = "Downloads ফোল্ডারে সেভ হয়েছে।"
    except Exception as e:
        text = f"ডাউনলোড হয়নি: {e}"
    root.after(0, done, text)

def done(text):
    status.config(text=text)
    button.config(state="normal")

def start():
    url = entry.get().strip()
    if not url.startswith("http"):
        status.config(text="সঠিক লিংক দিন।")
        return
    button.config(state="disabled")
    status.config(text="ডাউনলোড হচ্ছে, অপেক্ষা করুন…")
    threading.Thread(target=work, args=(url,), daemon=True).start()

root = tk.Tk()
root.title("Namao - ভিডিও ডাউনলোডার")
root.geometry("560x260")
tk.Label(root, text="ভিডিওর লিংক পেস্ট করুন", font=("Nirmala UI", 14)).pack(pady=(24, 8))
entry = tk.Entry(root, font=("Segoe UI", 11))
entry.pack(fill="x", padx=24, ipady=6)
button = tk.Button(root, text="ডাউনলোড করুন", font=("Nirmala UI", 12), command=start)
button.pack(pady=16)
status = tk.Label(root, wraplength=510, font=("Nirmala UI", 10))
status.pack()
root.mainloop()
