import React, { forwardRef, useEffect, useImperativeHandle, useRef } from 'react';

function configureCanvas(canvas, fallbackWidth, fallbackHeight) {
  const rect = canvas.getBoundingClientRect();
  const width = Math.max(1, rect.width || fallbackWidth);
  const height = Math.max(1, rect.height || fallbackHeight);
  const ratio = window.devicePixelRatio || 1;
  const pixelWidth = Math.round(width * ratio);
  const pixelHeight = Math.round(height * ratio);
  if (canvas.width !== pixelWidth || canvas.height !== pixelHeight) {
    canvas.width = pixelWidth;
    canvas.height = pixelHeight;
  }
  const ctx = canvas.getContext('2d');
  ctx.setTransform(pixelWidth / width, 0, 0, pixelHeight / height, 0, 0);
  ctx.lineWidth = 2.5;
  ctx.lineCap = 'round';
  ctx.lineJoin = 'round';
  ctx.strokeStyle = '#111827';
  return ctx;
}

function pointOf(event, canvas) {
  const rect = canvas.getBoundingClientRect();
  return { x: event.clientX - rect.left, y: event.clientY - rect.top };
}

const SignatureCanvas = forwardRef(function SignatureCanvas({
  className,
  testId,
  fallbackWidth = 620,
  fallbackHeight = 180,
  onInkChange
}, ref) {
  const canvasRef = useRef(null);
  const drawing = useRef(false);
  const hasInkRef = useRef(false);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return undefined;
    configureCanvas(canvas, fallbackWidth, fallbackHeight);
    const frame = requestAnimationFrame(() => {
      if (canvasRef.current && !hasInkRef.current) {
        configureCanvas(canvasRef.current, fallbackWidth, fallbackHeight);
      }
    });
    return () => cancelAnimationFrame(frame);
  }, [fallbackWidth, fallbackHeight]);

  const setInk = (value) => {
    hasInkRef.current = value;
    if (onInkChange) onInkChange(value);
  };

  const clear = () => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    ctx.save();
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.clearRect(0, 0, canvas.width, canvas.height);
    ctx.restore();
    drawing.current = false;
    setInk(false);
  };

  useImperativeHandle(ref, () => ({
    clear,
    toDataURL: () => (canvasRef.current ? canvasRef.current.toDataURL('image/png') : '')
  }));

  const down = (event) => {
    event.preventDefault();
    const canvas = canvasRef.current;
    if (!canvas) return;
    if (!hasInkRef.current) {
      configureCanvas(canvas, fallbackWidth, fallbackHeight);
    }
    if (event.currentTarget.setPointerCapture) {
      event.currentTarget.setPointerCapture(event.pointerId);
    }
    const ctx = canvas.getContext('2d');
    const { x, y } = pointOf(event, canvas);
    drawing.current = true;
    ctx.beginPath();
    ctx.moveTo(x, y);
  };

  const move = (event) => {
    if (!drawing.current) return;
    event.preventDefault();
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext('2d');
    const { x, y } = pointOf(event, canvas);
    ctx.lineTo(x, y);
    ctx.stroke();
    if (!hasInkRef.current) setInk(true);
  };

  const end = () => {
    drawing.current = false;
  };

  return (
    <canvas
      ref={canvasRef}
      className={className}
      data-testid={testId}
      onPointerDown={down}
      onPointerMove={move}
      onPointerUp={end}
      onPointerCancel={end}
    />
  );
});

export default SignatureCanvas;
