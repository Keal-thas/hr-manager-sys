import React, { useState } from 'react';
import { Button, Modal, Upload, message } from 'antd';
import { UploadOutlined } from '@ant-design/icons';
import api from '../../api';

// 历史批次的纸质签字件由管理员代传
export default function OfflineSignatureModal({ record, onClose, onDone }) {
  const [fileList, setFileList] = useState([]);
  const [uploading, setUploading] = useState(false);

  const submit = async () => {
    if (!fileList.length) {
      message.warning('请选择签字文件');
      return;
    }
    const formData = new FormData();
    formData.append('file', fileList[0].originFileObj);
    setUploading(true);
    try {
      await api.post('/internal/admin/attendance/records/offline-signature', formData, { params: { id: record.id } });
      message.success('线下签字已上传');
      onDone();
    } finally {
      setUploading(false);
    }
  };

  return (
    <Modal title="线下签字上传" open onCancel={onClose} onOk={submit} okText="上传并确认" confirmLoading={uploading}>
      <p className="muted">{record.employeeNo} {record.name}</p>
      <Upload
        accept="image/*,.pdf"
        beforeUpload={() => false}
        fileList={fileList}
        maxCount={1}
        onChange={({ fileList: list }) => setFileList(list)}
      >
        <Button icon={<UploadOutlined />}>选择图片或PDF</Button>
      </Upload>
    </Modal>
  );
}
