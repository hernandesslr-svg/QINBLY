# Plano de fundo da conversa

- Fundos em `ChatBackgrounds.kt`: Padrão (sem fundo) primeiro, 8 cores lisas clarinhas (chaves `c_branco`, `c_azul`, ...) e 8 estampas (`e_memphis`, `e_escamas`, `e_topo`, `e_constelacoes`, `e_folhagem`, `e_boho`, `e_losangos`, `e_rabiscos`; imagens `qf_*.jpg` em `drawable-nodpi`).
- Nos fundos claros as letras sobre o fundo ficam escuras e o balão de quem recebe fica branco; nas estampas as letras ficam claras e o balão de quem recebe é azul-escuro.
- Fundos antigos (`f01`..`f15`) não existem mais: quem tinha um deles volta ao padrão.
- O fundo vale para as duas pessoas e quem mudar por último vale.
- A troca vai como mensagem de sistema com o corpo `qinbly:bg:<chave>` (`none` = sem fundo). Não há tabela nova.
- No chat, essa mensagem aparece como aviso ("fulano mudou o plano de fundo"); o fundo mostrado é o da última mensagem desse tipo
  (guardada também em `chat_bg_<usuário>` no aparelho, para quando a conversa é longa).
- Na lista de conversas e no servidor (`previewOf` em `gateway.ts`) a última mensagem aparece como "Plano de fundo alterado".
- Escolha em Informações da conversa › Plano de fundo.
