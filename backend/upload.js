const multer = require("multer");
const path = require("path");
const fs = require("fs");

const dataDir = process.env.DATA_DIR || __dirname;
const uploadDir = path.join(dataDir, "uploads");

if (!fs.existsSync(uploadDir)) {
    fs.mkdirSync(uploadDir, { recursive: true });
}

const storage = multer.diskStorage({
    destination: (req, file, cb) => {
        cb(null, uploadDir);
    },
    filename: (req, file, cb) => {
        const ext = path.extname(file.originalname).toLowerCase();
        cb(null, "video-" + Date.now() + ext);
    }
});

const upload = multer({
    storage,
    limits: {
        fileSize: 500 * 1024 * 1024
    },
    fileFilter: (req, file, cb) => {
        const allowed = [
            "video/mp4",
            "video/webm",
            "video/quicktime"
        ];

        if (allowed.includes(file.mimetype)) {
            cb(null, true);
        } else {
            cb(new Error("Format video tidak didukung"));
        }
    }
});

module.exports = upload;
