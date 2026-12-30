import React, { useState } from 'react';
import { Button, Input, Modal, Space, Table, Upload, message } from 'antd';
import { UploadOutlined } from '@ant-design/icons';
import api, { BATCH_TIMEOUT } from '../../api';
import usePagedList from '../../hooks/usePagedList';
import { tableColumn } from '../../attendanceColumns';

export default function PenaltiesModal({ batch, columns, onClose }) {
  const penalties = usePagedList('/internal/admin/attendance/batches/penalties', { batchId: batch.id });
  const [fileList, setFileList] = useState([]);
  const [uploading, setUploading] = useState(false);

  const upload = async () => {
    if (!fileList.length) {
      message.warning('请选择考勤异常 Excel 文件');
      return;
    }
    const formData = new FormData();
    formData.append('file', fileList[0].originFileObj);
    setUploading(true);
    try {
      await api.post('/internal/admin/attendance/batches/penalties/upload', formData,
        { params: { batchId: batch.id }, timeout: BATCH_TIMEOUT });
      message.success('异常清单上传成功');
      setFileList([]);
      penalties.reload();
    } finally {
      setUploading(false);
    }
  };

  return (
    <Modal title={`${batch.batchYear} 年 ${batch.batchMonth} 月异常明细`} open onCancel={onClose} footer={null} width={900}>
      <Space style={{ marginBottom: 12 }}>
        <Upload
          accept=".xlsx,.xls"
          beforeUpload={() => false}
          fileList={fileList}
          maxCount={1}
          onChange={({ fileList: list }) => setFileList(list)}
        >
          <Button icon={<UploadOutlined />}>选择异常清单</Button>
        </Upload>
        <Button type="primary" loading={uploading} onClick={upload}>上传异常清单</Button>
        <Input.Search placeholder="编号 / 工号 / 姓名" allowClear onSearch={(keyword) => penalties.search({ keyword })} />
      </Space>
      <Table
        rowKey="id"
        size="small"
        scroll={{ x: 'max-content' }}
        {...penalties.tableProps}
        columns={columns.penalty.map((column) => tableColumn(column))}
      />
    </Modal>
  );
}
