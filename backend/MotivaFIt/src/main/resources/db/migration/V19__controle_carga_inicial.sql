CREATE TABLE carga_inicial (
    nome VARCHAR(100) PRIMARY KEY,
    concluida_em TIMESTAMPTZ
);

INSERT INTO carga_inicial (nome) VALUES ('producao-v1');
