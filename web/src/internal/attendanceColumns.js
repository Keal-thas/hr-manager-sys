import { useEffect, useState } from 'react';
import api from './api';

export { columnLabel, columnValue, tableColumn, fieldRows } from '../shared/attendance';

export function useAttendanceColumns() {
  const [columns, setColumns] = useState({ attendance: [], penalty: [] });
  useEffect(() => {
    api.get('/external/attendance/columns').then(setColumns).catch(() => {});
  }, []);
  return columns;
}
