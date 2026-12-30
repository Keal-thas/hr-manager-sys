import { useEffect, useState } from 'react';
import api from '../api';

// 分页列表: 查询条件和页码放在一起, 变化即重新请求; 返回值里的 tableProps 直接给 Table
export default function usePagedList(url, initialFilters = {}) {
  const [query, setQuery] = useState({ page: 1, size: 10, ...initialFilters });
  const [data, setData] = useState({ records: [], total: 0 });
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    // 条件连续变化时只用最后一次请求的结果
    let stale = false;
    setLoading(true);
    api.get(url, { params: query })
      .then((result) => { if (!stale) setData(result); })
      .catch(() => {}) // 错误提示由 api 统一处理
      .finally(() => { if (!stale) setLoading(false); });
    return () => { stale = true; };
  }, [url, query]);

  return {
    query,
    // 改条件回到第一页
    search: (filters) => setQuery((old) => ({ ...old, ...filters, page: 1 })),
    // 条件和页码不变, 重新请求
    reload: () => setQuery((old) => ({ ...old })),
    tableProps: {
      loading,
      dataSource: data.records,
      pagination: {
        current: query.page,
        pageSize: query.size,
        total: data.total,
        showSizeChanger: true,
        onChange: (page, size) => setQuery((old) => ({ ...old, page, size }))
      }
    }
  };
}
