import { useState } from 'react';
import { Mic, MicOff, ArrowRight, RotateCcw } from 'lucide-react';
import PosePlayer, { PoseData } from '../../components/PosePlayer';
import { useSpeechInput } from '../../hooks/useSpeechInput.ts';
import api from '../../services/api';

const SIGN_LANGUAGES = [
    { code: 'ase', label: 'ASL (Mỹ)' },
    { code: 'bfi', label: 'BSL (Anh)' },
    { code: 'sgg', label: 'Swiss German SL' },
];

export default function TextToSign() {
    const [text, setText]         = useState('');
    const [signedLang, setLang]   = useState('ase');
    const [poseData, setPoseData] = useState<PoseData | null>(null);
    const [loading, setLoading]   = useState(false);
    const [error, setError]       = useState('');
    const [fromCache, setFromCache] = useState(false);

    const { isListening, startListening, stopListening } = useSpeechInput({
        lang: 'en-US',
        onResult: (t) => setText(t),
        onError:  (e) => setError(`Lỗi mic: ${e}`),
    });

    const handleTranslate = async () => {
        if (!text.trim() || loading) return;
        setLoading(true);
        setError('');
        setPoseData(null);

        try {
            const res = await api.post('/api/translate/text-to-pose', {
                text: text.trim(),
                spokenLang: 'en',
                signedLang,
            });
            setPoseData(res.data.poseData);
            setFromCache(res.data.fromCache ?? false);
        } catch (e: any) {
            const msg = e.response?.data?.message || e.message;
            if (msg?.includes('khởi động')) {
                setError('⏳ AI service đang khởi động (cold start), thử lại sau 30 giây...');
            } else {
                setError(`Lỗi: ${msg}`);
            }
        } finally {
            setLoading(false);
        }
    };

    return (
        <div className="space-y-4">
            {/* Input panel */}
            <div className="bg-white rounded-2xl shadow-sm border border-gray-100 p-4">
        <textarea
            value={text}
            onChange={(e) => setText(e.target.value)}
            onKeyDown={(e) => e.key === 'Enter' && !e.shiftKey && handleTranslate()}
            placeholder="Nhập văn bản hoặc nhấn 🎤 để nói..."
            className="w-full h-28 resize-none text-lg outline-none text-gray-800 placeholder-gray-400"
            maxLength={200}
        />
                <div className="flex items-center justify-between pt-3 border-t border-gray-100">
                    <div className="flex items-center gap-2">
                        {/* Microphone */}
                        <button
                            onClick={isListening ? stopListening : startListening}
                            className={`flex items-center gap-1.5 px-3 py-2 rounded-full text-sm font-medium
                transition-all ${isListening
                                ? 'bg-red-500 text-white shadow-md animate-pulse'
                                : 'bg-gray-100 text-gray-600 hover:bg-gray-200'}`}
                        >
                            {isListening ? <MicOff size={16} /> : <Mic size={16} />}
                            {isListening ? 'Dừng' : 'Nói'}
                        </button>

                        {/* Language selector */}
                        <select
                            value={signedLang}
                            onChange={(e) => setLang(e.target.value)}
                            className="text-sm border border-gray-200 rounded-lg px-3 py-2 bg-white text-gray-700"
                        >
                            {SIGN_LANGUAGES.map((l) => (
                                <option key={l.code} value={l.code}>{l.label}</option>
                            ))}
                        </select>
                    </div>

                    {/* Translate button */}
                    <button
                        onClick={handleTranslate}
                        disabled={loading || !text.trim()}
                        className="flex items-center gap-2 px-5 py-2 bg-blue-600 text-white
              rounded-full font-medium hover:bg-blue-700 disabled:opacity-40
              disabled:cursor-not-allowed transition-all"
                    >
                        {loading ? (
                            <span className="flex items-center gap-2">
                <span className="w-4 h-4 border-2 border-white border-t-transparent
                  rounded-full animate-spin" />
                Đang dịch...
              </span>
                        ) : (
                            <><span>Dịch</span><ArrowRight size={16} /></>
                        )}
                    </button>
                </div>
            </div>

            {/* Error */}
            {error && (
                <div className="bg-amber-50 border border-amber-200 text-amber-800
          px-4 py-3 rounded-xl text-sm">
                    {error}
                </div>
            )}

            {/* Pose animation output */}
            {poseData && (
                <div className="rounded-2xl overflow-hidden shadow-lg">
                    <div className="px-4 py-2 bg-gray-800 flex items-center justify-between">
                        <span className="text-gray-300 text-sm font-medium">Ký hiệu tương ứng</span>
                        <div className="flex items-center gap-2">
                            {fromCache && (
                                <span className="text-xs text-green-400 bg-green-900 px-2 py-0.5 rounded-full">
                  cached
                </span>
                            )}
                            <button
                                onClick={() => setPoseData(null)}
                                className="text-gray-400 hover:text-white transition-colors"
                            >
                                <RotateCcw size={14} />
                            </button>
                        </div>
                    </div>
                    <PosePlayer poseData={poseData} />
                </div>
            )}
        </div>
    );
}