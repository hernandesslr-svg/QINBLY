-- 29: balão de mensagem de cada pessoa (tela "Meu balão" no chat).
-- Texto vazio = balão padrão. Valores: coracoes, azul, estrelas, trevo, ossinhos, verde, lilas, creme, rosa, coracao.
alter table public.profiles add column if not exists chat_bubble text not null default '';
alter table public.profiles drop constraint if exists profiles_chat_bubble_chk;
alter table public.profiles add constraint profiles_chat_bubble_chk check (chat_bubble in ('', 'violeta', 'degrade', 'vidro', 'contorno', 'escuro', 'branco', 'lilas', 'rosa', 'coracoes', 'azul', 'estrelas', 'trevo', 'ossinhos', 'verde', 'creme', 'coracao'));
