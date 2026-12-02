-- Estabelecimentos de um cliente e histórico dos planos (produtos) que cada um usou.
--
-- Um cliente (empresa) tem vários estabelecimentos; cada estabelecimento usa exatamente
-- um produto/plano por vez. O produto vive em outro serviço (product), com outro banco,
-- então produto_id é só uma referência: não existe chave estrangeira para ele.

create table establishment (
    id                uuid         primary key,
    client_id         uuid         not null,
    nome              varchar(150) not null,
    cidade            varchar(100),
    uf                varchar(2),
    telefone          varchar(20),
    produto_id        bigint       not null,
    status            varchar(10)  not null,
    data_cadastro     timestamptz  not null,
    data_atualizacao  timestamptz  not null,
    constraint fk_establishment_client foreign key (client_id) references client (id),
    constraint ck_establishment_status check (status in ('ATIVO', 'INATIVO')),
    constraint ck_establishment_uf check (uf is null or uf ~ '^[A-Z]{2}$'),
    constraint ck_establishment_produto check (produto_id > 0)
);

create index idx_establishment_client on establishment (client_id);
-- Usado para contar estabelecimentos ativos por produto (Dashboard e aviso ao inativar produto).
create index idx_establishment_produto_status on establishment (produto_id, status);

-- Cada linha é um período em que o estabelecimento usou um produto.
-- data_fim nula = período atual. Ao trocar de plano (ou inativar), o período atual é fechado.
create table establishment_plan_history (
    id                uuid        primary key,
    establishment_id  uuid        not null,
    produto_id        bigint      not null,
    data_inicio       timestamptz not null,
    data_fim          timestamptz,
    constraint fk_plan_history_establishment foreign key (establishment_id) references establishment (id),
    constraint ck_plan_history_periodo check (data_fim is null or data_fim >= data_inicio)
);

create index idx_plan_history_establishment on establishment_plan_history (establishment_id, data_inicio);
-- No máximo um período aberto por estabelecimento.
create unique index uk_plan_history_open on establishment_plan_history (establishment_id) where data_fim is null;
