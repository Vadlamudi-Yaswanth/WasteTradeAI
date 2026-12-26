import { useEffect, useRef, useState, type ChangeEvent } from 'react';
import { Languages, Mic, Sparkles, Square, Upload, X } from 'lucide-react';
import { Button } from './Button';
import { FormField, fieldInputClass } from './FormField';
import { InlineAlert } from './InlineAlert';
import { extractErrorMessage } from '../services/api';
import { extractDraft, transcribeAudio, translateText } from '../services/aiService';
import {
  MAYURA_LANGUAGES,
  type DraftResponse,
  type DraftTargetType,
} from '../types/ai';

export interface AiAssistPanelProps {
  targetType: DraftTargetType;
  onApplyDraft: (draft: DraftResponse) => void;
}

export function AiAssistPanel({ targetType, onApplyDraft }: AiAssistPanelProps) {
  const [notes, setNotes] = useState('');
  const [isRecording, setIsRecording] = useState(false);
  const [busyAction, setBusyAction] = useState<'transcribe' | 'draft' | 'translate' | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);
  const [warnings, setWarnings] = useState<string[]>([]);

  const [sourceLang, setSourceLang] = useState('auto');
  const [targetLang, setTargetLang] = useState('en-IN');
  const [pendingTranslation, setPendingTranslation] = useState<string | null>(null);

  const mediaRecorderRef = useRef<MediaRecorder | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const chunksRef = useRef<Blob[]>([]);
  const abortRef = useRef<AbortController | null>(null);

  useEffect(() => {
    return () => {
      abortRef.current?.abort();
      streamRef.current?.getTracks().forEach((track) => track.stop());
    };
  }, []);

  const stopTracks = () => {
    streamRef.current?.getTracks().forEach((track) => track.stop());
    streamRef.current = null;
  };

  const cancelRequest = () => {
    abortRef.current?.abort();
    abortRef.current = null;
    setBusyAction(null);
    setStatusMessage('AI request cancelled. Your manual entries are preserved.');
  };

  const runTranscribe = async (blob: Blob, filename: string) => {
    setError(null);
    setStatusMessage(null);
    setWarnings([]);
    setBusyAction('transcribe');
    const controller = new AbortController();
    abortRef.current = controller;
    try {
      const result = await transcribeAudio(
        blob,
        filename,
        sourceLang === 'auto' ? undefined : sourceLang,
        controller.signal
      );
      if (result.transcript) {
        setNotes((prev) => (prev.trim() ? `${prev.trim()} ${result.transcript}` : result.transcript));
        setStatusMessage('Transcript added for review. Edit it before generating a draft.');
      }
      setWarnings(result.warnings);
    } catch (err) {
      if (controller.signal.aborted) return;
      setError(extractErrorMessage(err));
    } finally {
      abortRef.current = null;
      setBusyAction(null);
    }
  };

  const startRecording = async () => {
    setError(null);
    setStatusMessage(null);
    if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
      setError('Voice recording is not supported in this browser. Upload an audio file or type manually.');
      return;
    }
    try {
      const stream = await navigator.mediaDevices.getUserMedia({ audio: true });
      streamRef.current = stream;
      chunksRef.current = [];
      const recorder = new MediaRecorder(stream);
      mediaRecorderRef.current = recorder;

      recorder.ondataavailable = (event) => {
        if (event.data.size > 0) chunksRef.current.push(event.data);
      };
      recorder.onstop = () => {
        stopTracks();
        const blob = new Blob(chunksRef.current, { type: recorder.mimeType || 'audio/webm' });
        if (blob.size > 0) {
          void runTranscribe(blob, 'recording.webm');
        }
      };

      recorder.start();
      setIsRecording(true);
    } catch {
      stopTracks();
      setError('Microphone permission was denied. You can upload an audio file or type manually.');
    }
  };

  const stopRecording = () => {
    if (mediaRecorderRef.current && mediaRecorderRef.current.state !== 'inactive') {
      mediaRecorderRef.current.stop();
    }
    setIsRecording(false);
  };

  const handleAudioFile = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    void runTranscribe(file, file.name);
  };

  const handleTranslate = async () => {
    if (!notes.trim()) {
      setError('Enter or record text before translating.');
      return;
    }
    setError(null);
    setStatusMessage(null);
    setPendingTranslation(null);
    setBusyAction('translate');
    const controller = new AbortController();
    abortRef.current = controller;
    try {
      const result = await translateText(
        {
          text: notes.trim(),
          sourceLanguageCode: sourceLang,
          targetLanguageCode: targetLang,
        },
        controller.signal
      );
      setPendingTranslation(result.translatedText);
      setStatusMessage('Review the translated text below before replacing your input.');
    } catch (err) {
      if (controller.signal.aborted) return;
      setError(extractErrorMessage(err));
    } finally {
      abortRef.current = null;
      setBusyAction(null);
    }
  };

  const handleExtractDraft = async () => {
    if (!notes.trim()) {
      setError('Enter or record a description before generating draft suggestions.');
      return;
    }
    setError(null);
    setStatusMessage(null);
    setWarnings([]);
    setBusyAction('draft');
    const controller = new AbortController();
    abortRef.current = controller;
    try {
      const draft = await extractDraft({ targetType, text: notes.trim() }, controller.signal);
      onApplyDraft(draft);
      setWarnings(draft.warnings);
      setStatusMessage(
        draft.suggestedFields.length > 0
          ? `Applied suggestions to: ${draft.suggestedFields.join(', ')}. Review all fields before saving or publishing.`
          : 'No structured fields could be extracted. Please fill in the form manually.'
      );
    } catch (err) {
      if (controller.signal.aborted) return;
      setError(extractErrorMessage(err));
    } finally {
      abortRef.current = null;
      setBusyAction(null);
    }
  };

  return (
    <section
      aria-label="Optional AI draft assistance"
      className="rounded-[12px] border border-emerald/30 bg-mint/45 p-4 sm:p-5 space-y-4"
    >
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div className="flex items-start gap-2.5">
          <div className="mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg bg-forest text-white">
            <Sparkles className="h-4 w-4" aria-hidden="true" />
          </div>
          <div>
            <h2 className="text-base font-semibold text-ink">AI drafting assistant (optional)</h2>
            <p className="text-xs text-secondary">
              Speak, upload audio, translate, or describe your {targetType.toLowerCase()} in plain
              language. Every suggestion stays editable — nothing publishes automatically.
            </p>
          </div>
        </div>
        {busyAction && (
          <Button variant="secondary" icon={<X className="h-4 w-4" />} onClick={cancelRequest}>
            Cancel
          </Button>
        )}
      </div>

      {error && <InlineAlert tone="error">{error}</InlineAlert>}
      {statusMessage && <InlineAlert tone="info">{statusMessage}</InlineAlert>}
      {warnings.length > 0 && (
        <InlineAlert tone="warning">
          <ul className="list-disc space-y-0.5 pl-4">
            {warnings.map((w) => (
              <li key={w}>{w}</li>
            ))}
          </ul>
        </InlineAlert>
      )}

      <FormField
        id={`ai-notes-${targetType}`}
        label="Voice transcript or description"
        hint="Example: 1200 kg Grade A Aluminium Scrap in Pune at ₹185 per kg."
      >
        <textarea
          id={`ai-notes-${targetType}`}
          rows={3}
          value={notes}
          onChange={(e) => setNotes(e.target.value)}
          placeholder="Type or record material details in English or supported Indian languages…"
          className={fieldInputClass}
        />
      </FormField>

      {/* Voice + Draft actions */}
      <div className="flex flex-wrap items-center gap-2">
        {!isRecording ? (
          <Button
            variant="secondary"
            icon={<Mic className="h-4 w-4" />}
            disabled={busyAction !== null}
            onClick={() => void startRecording()}
          >
            Record voice
          </Button>
        ) : (
          <Button
            variant="danger"
            icon={<Square className="h-4 w-4" />}
            onClick={stopRecording}
          >
            Stop recording
          </Button>
        )}

        <label className="inline-flex min-h-[44px] cursor-pointer items-center justify-center gap-2 rounded-[10px] border border-border-subtle bg-white px-4 py-2 text-sm font-medium text-ink transition-colors hover:bg-canvas">
          <Upload className="h-4 w-4" aria-hidden="true" />
          <span>{busyAction === 'transcribe' ? 'Transcribing…' : 'Upload audio'}</span>
          <input
            type="file"
            accept="audio/*,.webm,.ogg,.mp3,.wav,.m4a,.flac"
            onChange={handleAudioFile}
            disabled={busyAction !== null || isRecording}
            className="sr-only"
          />
        </label>

        <Button
          onClick={() => void handleExtractDraft()}
          isLoading={busyAction === 'draft'}
          disabled={isRecording || (busyAction !== null && busyAction !== 'draft')}
          icon={<Sparkles className="h-4 w-4" />}
        >
          Fill draft fields
        </Button>
      </div>

      {/* Translation controls */}
      <div className="grid grid-cols-1 gap-3 border-t border-emerald/20 pt-3 sm:grid-cols-[1fr_1fr_auto] sm:items-end">
        <FormField id={`ai-src-lang-${targetType}`} label="Source language">
          <select
            id={`ai-src-lang-${targetType}`}
            value={sourceLang}
            onChange={(e) => setSourceLang(e.target.value)}
            className={fieldInputClass}
          >
            <option value="auto">Auto-detect</option>
            {MAYURA_LANGUAGES.map((lang) => (
              <option key={lang.code} value={lang.code}>
                {lang.label}
              </option>
            ))}
          </select>
        </FormField>

        <FormField id={`ai-tgt-lang-${targetType}`} label="Translate to">
          <select
            id={`ai-tgt-lang-${targetType}`}
            value={targetLang}
            onChange={(e) => setTargetLang(e.target.value)}
            className={fieldInputClass}
          >
            {MAYURA_LANGUAGES.map((lang) => (
              <option key={lang.code} value={lang.code}>
                {lang.label}
              </option>
            ))}
          </select>
        </FormField>

        <Button
          variant="secondary"
          icon={<Languages className="h-4 w-4" />}
          isLoading={busyAction === 'translate'}
          disabled={isRecording || (busyAction !== null && busyAction !== 'translate')}
          onClick={() => void handleTranslate()}
        >
          Translate
        </Button>
      </div>

      {/* Review translated text before replacing */}
      {pendingTranslation !== null && (
        <div className="space-y-3 rounded-[10px] border border-border-subtle bg-white p-4">
          <p className="text-xs font-semibold uppercase tracking-wide text-secondary">
            Translated text preview
          </p>
          <p className="whitespace-pre-line text-sm text-ink">{pendingTranslation}</p>
          <div className="flex flex-wrap gap-2">
            <Button
              onClick={() => {
                setNotes(pendingTranslation);
                setPendingTranslation(null);
                setStatusMessage('Original text replaced with reviewed translation.');
              }}
            >
              Replace text
            </Button>
            <Button variant="secondary" onClick={() => setPendingTranslation(null)}>
              Keep original
            </Button>
          </div>
        </div>
      )}
    </section>
  );
}
