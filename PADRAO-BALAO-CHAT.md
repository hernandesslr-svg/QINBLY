# Balão de mensagem de cada pessoa (chat)

Cada pessoa escolhe a **cor do próprio balão** em **Meu balão** (menu ⋮ da conversa ou Informações da conversa).
- O balão escolhido aparece **só nas mensagens que essa pessoa manda**.
- Quem conversa com ela vê essa cor nas mensagens dela. Cada um vê o balão do outro.
- Só mensagens de texto usam o balão colorido. Foto, áudio, figurinha, enquete, arquivo e publicação compartilhada continuam como antes.

## Cores (esboço "balões simples")
Violeta, Degradê, Vidro (fumê translúcido), Contorno, Escuro, Branco, Lilás e Rosa. "Padrão" = balão de sempre.
No balão de Contorno a letra segue a cor do fundo do chat (fica legível em fundo claro e escuro).

## Como funciona
- Banco: `profiles.chat_bubble` (texto; vazio = padrão). Script: `SUPABASE/29_balao_do_chat.sql` (no D1 a coluna já existe e não tem restrição de valores).
- Valores aceitos na escrita: violeta, degrade, vidro, contorno, escuro, branco, lilas, rosa (validação em `functions/_lib/pg.js`). Valores antigos (coracoes, azul, ...) não existem mais no app: quem tinha um volta ao padrão.
- App: `ChatBubbles.kt` (lista de cores, desenho do balão, tela "Cor do meu balão"); `MessagesPage` em `MainActivity.kt` busca o balão da pessoa e o meu (`QinblyApi.getChatBubble`, `getMyChatBubble`, `setMyChatBubble`).
- Para uma cor nova: uma linha em `QinblyChatBubbles.all` + a chave em `pg.js` (e no `.sql`).
