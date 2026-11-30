# Balão de mensagem de cada pessoa (chat)

Cada pessoa escolhe o próprio balão em **Meu balão** (menu ⋮ da conversa ou Informações da conversa).
- O balão escolhido aparece **só nas mensagens que essa pessoa manda**.
- Quem conversa com ela vê esse balão nas mensagens dela. Cada um vê o balão do outro.
- Só mensagens de texto usam o balão com figura. Foto, áudio, figurinha, enquete, arquivo e publicação compartilhada continuam como antes.

## Como funciona
- Banco: `profiles.chat_bubble` (texto; vazio = padrão). Script: `SUPABASE/29_balao_do_chat.sql` (no D1 já foi criada a coluna).
- Valores aceitos: coracoes, azul, estrelas, trevo, ossinhos, verde, lilas, creme, rosa, coracao (validação em `functions/_lib/pg.js`).
- App: `ChatBubbles.kt` (lista de balões, desenho em 9 partes, tela "Meu balão"); `MessagesPage` em `MainActivity.kt` busca o balão da pessoa e o meu (`QinblyApi.getChatBubble`, `getMyChatBubble`, `setMyChatBubble`).
- Figuras em `res/drawable-nodpi/qb_*.png`, com fundo transparente e borda limpa (sem franja branca).
- Para um balão novo: PNG recortado limpo + uma linha em `QinblyChatBubbles.all` (fatias t/r/b/l = onde a figura estica; tx/ty = onde o texto cabe) + a chave em `pg.js` e no `.sql`.
