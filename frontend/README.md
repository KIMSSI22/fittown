# frontend

This template should help get you started developing with Vue 3 in Vite.

## Recommended IDE Setup

[VS Code](https://code.visualstudio.com/) + [Vue (Official)](https://marketplace.visualstudio.com/items?itemName=Vue.volar) (and disable Vetur).

## Recommended Browser Setup

- Chromium-based browsers (Chrome, Edge, Brave, etc.):
  - [Vue.js devtools](https://chromewebstore.google.com/detail/vuejs-devtools/nhdogjmejiglipccpnnnanhbledajbpd)
  - [Turn on Custom Object Formatter in Chrome DevTools](http://bit.ly/object-formatters)
- Firefox:
  - [Vue.js devtools](https://addons.mozilla.org/en-US/firefox/addon/vue-js-devtools/)
  - [Turn on Custom Object Formatter in Firefox DevTools](https://fxdx.dev/firefox-devtools-custom-object-formatters/)

## Customize configuration

See [Vite Configuration Reference](https://vite.dev/config/).

## Project Setup

```sh
npm install
```

### Compile and Hot-Reload for Development

```sh
npm run dev
```

### Compile and Minify for Production

```sh
npm run build
```

### Lint with [ESLint](https://eslint.org/)

```sh
npm run lint
```

### 게시판 에디터 (Tiptap)
- 게시글 본문 입력에 Tiptap(`@tiptap/vue-3`, `@tiptap/pm`, `@tiptap/starter-kit`)을 사용합니다. `package.json`에 들어 있어서 `npm install`만 하면 됩니다.
- 서버가 허용하는 서식(굵게, 기울임, 밑줄, 목록, 링크)만 켜 두었습니다. 서식을 늘리려면 서버의 `PostContentSanitizer` 허용 태그도 함께 늘려야 합니다.
- 컴포넌트: `src/components/board/PostEditor.vue`