-- 会话版本: 加一后, 该用户此前登录的会话全部失效
ALTER TABLE sys_user ADD COLUMN session_version INT NOT NULL DEFAULT 0;
