import { useEffect, useRef, useCallback } from 'react';

export interface PoseData {
    fps: number;
    width: number;
    height: number;
    total_frames: number;
    frames: Array<{
        keypoints: number[][];
        confidence: number[];
    }>;
    components: Array<{
        name: string;
        points: string[];
        limbs: number[][];
        colors: number[][];
    }>;
}

interface Props {
    poseData: PoseData;
}

export default function PosePlayer({ poseData }: Props) {
    const canvasRef = useRef<HTMLCanvasElement>(null);
    const frameRef  = useRef(0);
    const animRef   = useRef<number>();

    // Map component name → màu sắc
    const COMPONENT_COLORS: Record<string, string> = {
        'POSE_LANDMARKS':        '#00ff88',   // Xanh lá — thân người
        'LEFT_HAND_LANDMARKS':   '#4488ff',   // Xanh dương — tay trái
        'RIGHT_HAND_LANDMARKS':  '#ff8844',   // Cam — tay phải
        'FACE_LANDMARKS':        '#ffff44',   // Vàng — mặt
    };

    const drawFrame = useCallback((frameData: PoseData['frames'][0]) => {
        const canvas = canvasRef.current;
        if (!canvas) return;
        const ctx = canvas.getContext('2d')!;
        const W = canvas.width;
        const H = canvas.height;

        ctx.clearRect(0, 0, W, H);

        // Vẽ từng component (pose, tay trái, tay phải, mặt)
        let keypointOffset = 0;
        poseData.components.forEach((component) => {
            const color = COMPONENT_COLORS[component.name] || '#ffffff';
            const numPoints = component.points.length;
            const componentKps = frameData.keypoints.slice(
                keypointOffset,
                keypointOffset + numPoints
            );
            keypointOffset += numPoints;

            // Vẽ đường kết nối
            ctx.strokeStyle = color;
            ctx.lineWidth = component.name.includes('HAND') ? 2 : 3;
            component.limbs.forEach(([i, j]) => {
                const p1 = componentKps[i];
                const p2 = componentKps[j];
                if (!p1 || !p2 || (p1[0] === 0 && p1[1] === 0)) return;
                ctx.beginPath();
                ctx.moveTo(p1[0] * W, p1[1] * H);
                ctx.lineTo(p2[0] * W, p2[1] * H);
                ctx.stroke();
            });

            // Vẽ điểm keypoint
            ctx.fillStyle = color;
            componentKps.forEach((p) => {
                if (!p || (p[0] === 0 && p[1] === 0)) return;
                ctx.beginPath();
                ctx.arc(p[0] * W, p[1] * H, 4, 0, Math.PI * 2);
                ctx.fill();
            });
        });
    }, [poseData]);

    useEffect(() => {
        if (!poseData?.frames?.length) return;
        const msPerFrame = 1000 / (poseData.fps || 24);
        let lastTime = 0;

        const animate = (timestamp: number) => {
            if (timestamp - lastTime >= msPerFrame) {
                drawFrame(poseData.frames[frameRef.current]);
                frameRef.current = (frameRef.current + 1) % poseData.frames.length;
                lastTime = timestamp;
            }
            animRef.current = requestAnimationFrame(animate);
        };

        animRef.current = requestAnimationFrame(animate);
        return () => cancelAnimationFrame(animRef.current!);
    }, [poseData, drawFrame]);

    return (
        <canvas
            ref={canvasRef}
            width={poseData.width || 640}
            height={poseData.height || 480}
            className="w-full rounded-xl"
            style={{ background: '#111827' }}
        />
    );
}