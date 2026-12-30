import React from 'react';
import { Tag } from 'antd';

// 按 labels.js 的映射显示编码值, 未知值原样显示
export default function CodeTag({ map, value }) {
  const item = map[value];
  return <Tag color={item?.color || 'default'}>{item?.text || value}</Tag>;
}
