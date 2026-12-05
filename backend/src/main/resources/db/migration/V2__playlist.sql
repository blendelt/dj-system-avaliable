-- Playlists salvas. Colunas para listar e ordenar; o conteúdo (briefing, faixas, fluidez) vai
-- num documento JSON versionado, lido e escrito só pelo adaptador de persistência.
CREATE TABLE playlist (
  id VARCHAR(36) PRIMARY KEY,
  user_id VARCHAR(200) NOT NULL,
  name VARCHAR(120) NOT NULL,
  track_count INTEGER NOT NULL CHECK (track_count > 0),
  duration_minutes INTEGER NOT NULL,
  created_at TIMESTAMP WITH TIME ZONE NOT NULL,
  updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
  content TEXT NOT NULL
);

CREATE INDEX playlist_by_owner ON playlist (user_id, updated_at);
