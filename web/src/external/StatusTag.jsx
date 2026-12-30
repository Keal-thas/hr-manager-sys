import React from 'react';

export default function StatusTag({ status, map }) {
  return <span className={`m-tag m-tag-${status}`}>{map[status]?.text || status}</span>;
}
