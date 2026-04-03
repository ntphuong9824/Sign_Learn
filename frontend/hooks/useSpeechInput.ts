import { useState, useRef } from 'react';

interface Options {
    lang?: string;
    onResult: (text: string) => void;
    onError?: (error: string) => void;
}

export function useSpeechInput({ lang = 'en-US', onResult, onError }: Options) {
    const [isListening, setIsListening] = useState(false);
    const recognitionRef = useRef<any>(null);

    const startListening = () => {
        const SpeechRecognition =
            (window as any).SpeechRecognition ||
            (window as any).webkitSpeechRecognition;

        if (!SpeechRecognition) {
            onError?.('Trình duyệt không hỗ trợ. Dùng Chrome hoặc Edge.');
            return;
        }

        const recognition = new SpeechRecognition();
        recognition.lang = lang;
        recognition.continuous = false;
        recognition.interimResults = false;
        recognition.maxAlternatives = 1;

        recognition.onstart  = () => setIsListening(true);
        recognition.onend    = () => setIsListening(false);
        recognition.onerror  = (e: any) => {
            setIsListening(false);
            onError?.(e.error);
        };
        recognition.onresult = (e: any) => {
            const transcript = e.results[0][0].transcript;
            onResult(transcript);
        };

        recognitionRef.current = recognition;
        recognition.start();
    };

    const stopListening = () => {
        recognitionRef.current?.stop();
        setIsListening(false);
    };

    return { isListening, startListening, stopListening };
}