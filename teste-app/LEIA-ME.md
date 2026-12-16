# QINBLY Teste

App de teste, separado do app de verdade.

- Vive só nesta pasta (`teste-app/`) e na branch `teste-nova-interface`.
- Não usa nada de `app/`, não fala com o servidor e não tem dados reais (tudo é exemplo).
- `applicationId` próprio (`app.qinbly.teste`): instala ao lado do QINBLY normal.
- O APK sai pelo workflow "QINBLY Teste APK" (aba Actions → execução → Artifacts → `QINBLY-Teste-apk`).
  Não cria release, então não interfere na atualização automática do app de verdade.
- Visual: esboço "app de vídeos e publicações" (tema escuro, roxo como destaque).
- Barra de baixo: Início · Buscar · Criar · Mensagens · Perfil.
- Telas: Início ("Pra você" = publicações em lista com stories; "Mix" = vídeos em tela cheia), Comentários, Buscar,
  Mensagens (com Notificações e Novos seguidores), Conversa, Perfil (publicações em lista), Notificações, Configurações (menu do Perfil, com "Sair"),
  Criar (com "Quem pode ver") e Privacidade do post.
