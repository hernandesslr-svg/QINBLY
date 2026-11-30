# Plano de fundo da conversa

- 15 fundos em `app/src/main/res/drawable-nodpi/qf_01..qf_15.jpg` (chaves `f01`..`f15`), lista em `ChatBackgrounds.kt`.
- O fundo vale para as duas pessoas e quem mudar por último vale.
- A troca vai como mensagem de sistema com o corpo `qinbly:bg:<chave>` (`none` = sem fundo). Não há tabela nova.
- No chat, essa mensagem aparece como aviso ("fulano mudou o plano de fundo"); o fundo mostrado é o da última mensagem desse tipo
  (guardada também em `chat_bg_<usuário>` no aparelho, para quando a conversa é longa).
- Na lista de conversas e no servidor (`previewOf` em `gateway.ts`) a última mensagem aparece como "Plano de fundo alterado".
- Escolha em Informações da conversa › Plano de fundo.
