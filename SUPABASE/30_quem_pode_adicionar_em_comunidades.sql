-- Privacidade da conta: quem pode me adicionar em comunidades (all | following | nobody).
-- Quem não permitir recebe um convite (community_members.role = 'invited') em vez de ser adicionado direto.
alter table public.profiles
  add column if not exists who_can_add_community text not null default 'all'
  check (who_can_add_community in ('all','following','nobody'));
