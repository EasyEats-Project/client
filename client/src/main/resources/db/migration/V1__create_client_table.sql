create table client (
    id                uuid         primary key,
    razao_social      varchar(150) not null,
    nome_fantasia     varchar(150),
    cnpj              varchar(14)  not null,
    email             varchar(150) not null,
    telefone          varchar(20),
    status            varchar(10)  not null,
    data_cadastro     timestamptz  not null,
    data_atualizacao  timestamptz  not null,
    constraint uk_client_cnpj unique (cnpj),
    constraint ck_client_status check (status in ('ATIVO', 'INATIVO')),
    constraint ck_client_cnpj_formato check (cnpj ~ '^[A-Z0-9]{12}[0-9]{2}$')
);

create index idx_client_status on client (status);
