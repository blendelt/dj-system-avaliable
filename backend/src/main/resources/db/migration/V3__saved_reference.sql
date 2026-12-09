-- Biblioteca de referências: artistas e faixas que o DJ guarda para reusar em sets futuros.
-- name_key é o texto em minúsculas, para não guardar a mesma referência duas vezes.
CREATE TABLE saved_reference (
  user_id VARCHAR(200) NOT NULL,
  kind VARCHAR(10) NOT NULL, -- ARTIST ou TRACK (enum ReferenceKind)
  name VARCHAR(160) NOT NULL,
  name_key VARCHAR(160) NOT NULL,
  saved_at TIMESTAMP WITH TIME ZONE NOT NULL,
  PRIMARY KEY (user_id, kind, name_key)
);
