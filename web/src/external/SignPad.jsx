import React, { useRef, useState } from 'react';
import api from './api';
import SignatureCanvas from '../shared/SignatureCanvas';

export default function SignPad({ batchId, onDone, onBack }) {
  const padRef = useRef(null);
  const [agreed, setAgreed] = useState(false);
  const [hasInk, setHasInk] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  const submit = async () => {
    if (!agreed) return setError('请先勾选同意');
    if (!hasInk) return setError('请先签名');
    setError('');
    setSaving(true);
    try {
      await api.post('/external/my/attendance/confirm', {
        signatureImage: padRef.current.toDataURL(),
        agree: true
      }, { params: { batchId } });
      onDone();
    } catch (e) {
      setSaving(false);
    }
    return undefined;
  };

  return (
    <div data-testid="m-sign">
      <div className="m-bar"><span onClick={onBack}>‹ 返回</span><b>签字确认</b><span /></div>
      <div className="m-card">
        <div className="m-muted">请在下方空白处手写签名</div>
        <SignatureCanvas
          ref={padRef}
          className="m-pad"
          testId="m-pad"
          fallbackWidth={640}
          fallbackHeight={220}
          onInkChange={setHasInk}
        />
        <div className="m-right"><span className="m-link" onClick={() => padRef.current?.clear()}>重写</span></div>
      </div>
      <label className="m-agree">
        <input type="checkbox" checked={agreed} onChange={(e) => setAgreed(e.target.checked)} data-testid="m-agree" />
        <span>本人承诺已认真阅读本表中的内容，明白并认可其中的法律含义</span>
      </label>
      {error ? <div className="m-error">{error}</div> : null}
      <button className="m-btn" disabled={saving} onClick={submit} data-testid="m-submit">
        {saving ? '提交中…' : '确认并提交'}
      </button>
    </div>
  );
}
