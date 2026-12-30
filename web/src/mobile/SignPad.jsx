import React, { useEffect, useRef, useState } from 'react';
import api from '../api';

export default function SignPad({ batchId, onDone, onBack }) {
  const canvasRef = useRef(null);
  const drawing = useRef(false);
  const [agreed, setAgreed] = useState(false);
  const [hasInk, setHasInk] = useState(false);
  const [saving, setSaving] = useState(false);
  const [error, setError] = useState('');

  // 按设备像素比放大画布, 手机上线条才不糊; 绘制坐标用 CSS 像素
  useEffect(() => {
    const canvas = canvasRef.current;
    const ratio = window.devicePixelRatio || 1;
    const rect = canvas.getBoundingClientRect();
    canvas.width = rect.width * ratio;
    canvas.height = rect.height * ratio;
    const ctx = canvas.getContext('2d');
    ctx.scale(ratio, ratio);
    ctx.lineWidth = 3;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.strokeStyle = '#111827';
  }, []);

  const point = (event) => {
    const rect = canvasRef.current.getBoundingClientRect();
    return { x: event.clientX - rect.left, y: event.clientY - rect.top };
  };

  const down = (event) => {
    event.currentTarget.setPointerCapture(event.pointerId);
    const ctx = canvasRef.current.getContext('2d');
    const { x, y } = point(event);
    drawing.current = true;
    ctx.beginPath();
    ctx.moveTo(x, y);
  };

  const move = (event) => {
    if (!drawing.current) return;
    const ctx = canvasRef.current.getContext('2d');
    const { x, y } = point(event);
    ctx.lineTo(x, y);
    ctx.stroke();
    setHasInk(true);
  };

  const clear = () => {
    const canvas = canvasRef.current;
    canvas.getContext('2d').clearRect(0, 0, canvas.width, canvas.height);
    setHasInk(false);
  };

  const submit = async () => {
    if (!agreed) return setError('请先勾选同意');
    if (!hasInk) return setError('请先签名');
    setError('');
    setSaving(true);
    try {
      await api.post('/external/my/attendance/confirm', { signatureImage: canvasRef.current.toDataURL('image/png'), agree: true },
        { params: { batchId } });
      onDone();
    } catch (e) {
      setSaving(false);
    }
  };

  return (
    <div data-testid="m-sign">
      <div className="m-bar"><span onClick={onBack}>‹ 返回</span><b>签字确认</b><span /></div>
      <div className="m-card">
        <div className="m-muted">请在下方空白处手写签名</div>
        <canvas ref={canvasRef} className="m-pad" data-testid="m-pad"
          onPointerDown={down} onPointerMove={move} onPointerUp={() => { drawing.current = false; }}
          onPointerCancel={() => { drawing.current = false; }} />
        <div className="m-right"><span className="m-link" onClick={clear}>重写</span></div>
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
