const express = require("express");
const cors = require("cors");
const db = require("./database");
const upload = require("./upload");
require("dotenv").config();

const app = express();
const PORT = process.env.PORT || 3000;

app.use(cors());
app.use(express.json());

app.use("/videos", express.static(
  require("path").join(__dirname, "uploads")
));


app.get("/", (req, res) => {
  res.json({
    app: "SAILNIME API",
    version: "1.1.0",
    status: "online",
    database: "SQLite connected"
  });
});

// DAFTAR ANIME
app.get("/api/anime", (req, res) => {
  const anime = db.prepare(`
    SELECT * FROM anime ORDER BY created_at DESC
  `).all();

  res.json({
    success: true,
    total: anime.length,
    data: anime
  });
});

// DETAIL ANIME
app.get("/api/anime/:id", (req, res) => {
  const anime = db.prepare(
    "SELECT * FROM anime WHERE id = ?"
  ).get(req.params.id);

  if (!anime) {
    return res.status(404).json({
      success: false,
      message: "Anime tidak ditemukan"
    });
  }

  res.json({ success: true, data: anime });
});

// DAFTAR EPISODE
app.get("/api/anime/:id/episodes", (req, res) => {
  const anime = db.prepare(
    "SELECT id FROM anime WHERE id = ?"
  ).get(req.params.id);

  if (!anime) {
    return res.status(404).json({
      success: false,
      message: "Anime tidak ditemukan"
    });
  }

  const episodes = db.prepare(`
    SELECT * FROM episodes
    WHERE anime_id = ?
    ORDER BY number ASC
  `).all(req.params.id);

  res.json({ success: true, data: episodes });
});

// CREATOR: TAMBAH ANIME
app.post("/api/creator/anime", (req, res) => {
  const { title, description } = req.body;

  if (!title || !title.trim()) {
    return res.status(400).json({
      success: false,
      message: "Judul anime wajib diisi"
    });
  }

  const id = "anime-" + Date.now();

  db.prepare(`
    INSERT INTO anime (id, title, description)
    VALUES (?, ?, ?)
  `).run(id, title.trim(), description || "");

  const anime = db.prepare(
    "SELECT * FROM anime WHERE id = ?"
  ).get(id);

  res.status(201).json({
    success: true,
    message: "Anime tersimpan di database",
    data: anime
  });
});

// CREATOR: TAMBAH EPISODE
app.post("/api/creator/anime/:id/episodes", (req, res) => {
  const { number, title, videoUrl } = req.body;

  const anime = db.prepare(
    "SELECT id FROM anime WHERE id = ?"
  ).get(req.params.id);

  if (!anime) {
    return res.status(404).json({
      success: false,
      message: "Anime tidak ditemukan"
    });
  }

  if (!Number.isInteger(number) || number < 1 || !title || !title.trim()) {
    return res.status(400).json({
      success: false,
      message: "Nomor episode dan judul wajib valid"
    });
  }

  const id = "episode-" + Date.now();

  db.prepare(`
    INSERT INTO episodes (id, anime_id, number, title, video_url)
    VALUES (?, ?, ?, ?, ?)
  `).run(id, req.params.id, number, title.trim(), videoUrl || null);

  res.status(201).json({
    success: true,
    message: "Episode berhasil disimpan",
    id
  });
});


// CREATOR: UPLOAD VIDEO EPISODE
app.post("/api/creator/anime/:id/upload",
  upload.single("video"),
  (req, res) => {
    let savedFile = req.file ? req.file.path : null;

    try {
      const animeId = req.params.id;
      const anime = db.prepare(
        "SELECT id FROM anime WHERE id = ?"
      ).get(animeId);

      if (!anime) {
        if (savedFile) require("fs").unlinkSync(savedFile);
        return res.status(404).json({
          success: false,
          message: "Anime tidak ditemukan"
        });
      }

      if (!req.file) {
        return res.status(400).json({
          success: false,
          message: "File video belum dikirim"
        });
      }

      const number = Number(req.body.number);
      const title = (req.body.title || "").trim();

      if (!Number.isSafeInteger(number) || number < 1 || !title) {
        require("fs").unlinkSync(savedFile);
        return res.status(400).json({
          success: false,
          message: "Nomor episode dan judul wajib diisi dengan benar"
        });
      }

      const duplicate = db.prepare(`
        SELECT id FROM episodes
        WHERE anime_id = ? AND number = ?
      `).get(animeId, number);

      if (duplicate) {
        require("fs").unlinkSync(savedFile);
        return res.status(409).json({
          success: false,
          message: "Nomor episode tersebut sudah ada"
        });
      }

      const id = "episode-" + Date.now();
      const filename = req.file.filename;

      db.prepare(`
        INSERT INTO episodes
          (id, anime_id, number, title, video_url, status)
        VALUES (?, ?, ?, ?, ?, 'pending')
      `).run(id, animeId, number, title, filename);

      res.status(201).json({
        success: true,
        message: "Video dan data episode berhasil disimpan",
        data: {
          id,
          animeId,
          number,
          title,
          filename,
          size: req.file.size,
          status: "pending"
        }
      });

    } catch (error) {
      if (savedFile && require("fs").existsSync(savedFile)) {
        require("fs").unlinkSync(savedFile);
      }

      console.error("UPLOAD ERROR:", error);

      res.status(500).json({
        success: false,
        message: "Gagal menyimpan episode"
      });
    }
  }
);

app.listen(PORT, "0.0.0.0", () => {
  console.log("SAILNIME API berjalan!");
  console.log("Database SQLite terhubung.");
  console.log("Port: " + PORT);
});
