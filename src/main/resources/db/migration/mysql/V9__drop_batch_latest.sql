-- "最新批次" 就是年月最大的批次, 直接查询得到, 不再单独维护标记列
ALTER TABLE attendance_batch DROP COLUMN latest;
