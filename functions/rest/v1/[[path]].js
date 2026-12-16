import { handleRestV1 } from "../../_lib/extras.js";
export async function onRequest(context) {
  const { request, env, params } = context;
  const parts = Array.isArray(params.path) ? params.path : [params.path].filter(Boolean);
  // waitUntil deixa o push sair em segundo plano, sem atrasar a resposta.
  const withWait = Object.assign(Object.create(env), { waitUntil: (p) => context.waitUntil(p) });
  return handleRestV1(request, withWait, parts.join("/"));
}
