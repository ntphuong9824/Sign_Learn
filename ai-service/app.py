from fastapi import FastAPI, UploadFile, File, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from pose_format import Pose
import subprocess, tempfile, os, shutil, json

app = FastAPI(title="Sign Language AI Service")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

LEXICON_DIR = "/app/lexicons"

# ─── MODEL 1: TEXT → POSE ─────────────────────────────────────────────
class TextToPoseRequest(BaseModel):
    text: str
    spoken_language: str = "en"
    signed_language: str = "ase"

@app.post("/text-to-pose")
async def text_to_pose(req: TextToPoseRequest):
    try:
        with tempfile.TemporaryDirectory() as tmpdir:
            pose_path = os.path.join(tmpdir, "output.pose")

            result = subprocess.run([
                "text_to_gloss_to_pose",
                "--text", req.text,
                "--glosser", "simple",
                "--lexicon", LEXICON_DIR,
                "--spoken-language", req.spoken_language,
                "--signed-language", req.signed_language,
                "--pose", pose_path,
            ], capture_output=True, text=True, timeout=90)

            if not os.path.exists(pose_path):
                raise Exception(f"Pipeline lỗi: {result.stderr[:500]}")

            with open(pose_path, "rb") as f:
                pose = Pose.read(f.read())

            return serialize_pose(pose)

    except subprocess.TimeoutExpired:
        raise HTTPException(408, "Timeout — text quá dài hoặc server bận")
    except Exception as e:
        raise HTTPException(500, str(e))


# ─── MODEL 2: VIDEO → TEXT ────────────────────────────────────────────
@app.post("/video-to-text")
async def video_to_text(
        file: UploadFile = File(...),
        spoken_language: str = "en",
        signed_language: str = "ase"
):
    try:
        with tempfile.NamedTemporaryFile(suffix=".mp4", delete=False) as tmp:
            shutil.copyfileobj(file.file, tmp)
            tmp_path = tmp.name

        pose_path = tmp_path.replace(".mp4", ".pose")

        # Video → Pose (MediaPipe)
        subprocess.run([
            "video_to_pose",
            "--format", "mediapipe",
            "-i", tmp_path,
            "-o", pose_path,
        ], timeout=120, check=True)

        # Pose → Text (signwriting-translation nếu cài được)
        # Fallback: trả về thông báo
        result_text = "Chức năng nhận dạng đang được phát triển"

        return {"text": result_text, "status": "ok"}

    except Exception as e:
        raise HTTPException(500, str(e))
    finally:
        for p in [tmp_path, pose_path]:
            if 'p' in dir() and os.path.exists(p):
                os.unlink(p)


# ─── HEALTH CHECK ─────────────────────────────────────────────────────
@app.get("/health")
def health():
    return {"status": "ok", "lexicon_ready": os.path.exists(LEXICON_DIR)}


# ─── HELPER: Serialize .pose → JSON ──────────────────────────────────
def serialize_pose(pose: Pose) -> dict:
    import numpy as np
    data = pose.body.data
    conf = pose.body.confidence

    # Xử lý cả numpy array và masked array
    if hasattr(data, 'data'):
        data_np = data.data
        conf_np = conf.data if hasattr(conf, 'data') else np.ones_like(data_np[..., 0])
    else:
        data_np = np.array(data)
        conf_np = np.array(conf)

    frames = []
    for i in range(data_np.shape[0]):
        frames.append({
            "keypoints": data_np[i, 0].tolist(),
            "confidence": conf_np[i, 0].tolist() if conf_np.ndim == 3 else [],
        })

    components = []
    for c in pose.header.components:
        components.append({
            "name": c.name,
            "points": list(c.points),
            "limbs": [list(l) for l in c.limbs],
            "colors": [list(col) for col in c.colors] if hasattr(c, 'colors') else [],
        })

    return {
        "fps": float(pose.body.fps),
        "frames": frames,
        "components": components,
        "width": pose.header.dimensions.width,
        "height": pose.header.dimensions.height,
        "total_frames": len(frames),
    }