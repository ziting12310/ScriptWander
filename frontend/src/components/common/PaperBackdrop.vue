<template>
  <!--
    认证页装饰背景：宣纸底色 + 纸纤维颗粒 + 折角书签飘带 + 淡墨远山 + 朱砂印章
    纯装饰层，不拦截交互
  -->
  <div class="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
    <!-- 宣纸晕染底色 -->
    <div
      class="absolute inset-0"
      style="
        background:
          radial-gradient(60% 45% at 18% 20%, rgba(140, 94, 56, 0.1) 0%, rgba(248, 244, 236, 0) 70%),
          radial-gradient(55% 40% at 84% 14%, rgba(60, 79, 78, 0.09) 0%, rgba(248, 244, 236, 0) 72%),
          radial-gradient(90% 55% at 50% 112%, rgba(140, 94, 56, 0.14) 0%, rgba(248, 244, 236, 0) 72%);
      "
    ></div>

    <!-- 纸纤维颗粒 -->
    <svg class="absolute inset-0 h-full w-full opacity-70">
      <filter id="sw-paper-grain">
        <feTurbulence type="fractalNoise" baseFrequency="0.85" numOctaves="3" stitchTiles="stitch" />
        <feColorMatrix type="saturate" values="0" />
      </filter>
      <rect width="100%" height="100%" filter="url(#sw-paper-grain)" opacity="0.09" />
    </svg>

    <!-- 折角书签飘带 -->
    <span
      class="absolute top-0 left-[9%] h-16 w-4 bg-[#B0472F]/[0.13] sm:h-24 sm:w-5"
      style="clip-path: polygon(0 0, 100% 0, 100% 100%, 50% 78%, 0 100%)"
    ></span>
    <span
      class="absolute top-0 right-[17%] h-12 w-3.5 bg-[#3C4F4E]/[0.12] sm:h-20 sm:w-4"
      style="clip-path: polygon(0 0, 100% 0, 100% 100%, 50% 78%, 0 100%)"
    ></span>

    <!-- 淡墨远山 -->
    <svg class="absolute inset-x-0 bottom-0 h-[44%] w-full" viewBox="0 0 1440 480" preserveAspectRatio="none">
      <path
        d="M0 300 C160 240 250 286 380 232 C500 182 610 252 720 214 C840 172 950 240 1080 202 C1200 168 1330 232 1440 198 L1440 480 L0 480 Z"
        fill="#8C5E38"
        opacity="0.1"
      />
      <path
        d="M0 372 C140 326 240 358 360 318 C480 282 600 346 760 312 C900 282 1040 348 1180 318 C1300 292 1380 328 1440 312 L1440 480 L0 480 Z"
        fill="#3C4F4E"
        opacity="0.09"
      />
      <path
        d="M0 436 C180 402 300 428 460 404 C620 380 760 424 920 402 C1080 380 1240 416 1440 396 L1440 480 L0 480 Z"
        fill="#2C2620"
        opacity="0.06"
      />
    </svg>

    <!-- 水印大字 -->
    <span
      class="font-display absolute right-[3%] bottom-[2%] text-[clamp(140px,22vw,300px)] leading-none text-[#2C2620]/[0.045] select-none"
    >
      書
    </span>

    <!-- 朱砂印章 -->
    <div
      class="absolute top-[11%] right-[7%] hidden h-16 w-16 -rotate-6 items-center justify-center rounded-[5px] border-2 border-[#B0472F]/45 sm:flex"
    >
      <span
        class="font-display text-[13px] leading-[1.35] tracking-[0.12em] text-[#B0472F]/65"
        style="writing-mode: vertical-rl"
      >
        纸间行迹
      </span>
    </div>
    <div
      class="absolute bottom-[13%] left-[7%] hidden h-12 w-12 rotate-3 items-center justify-center rounded-[4px] border-2 border-[#B0472F]/35 sm:flex"
    >
      <span
        class="font-display text-[12px] leading-[1.3] tracking-[0.1em] text-[#B0472F]/55"
        style="writing-mode: vertical-rl"
      >
        行迹
      </span>
    </div>
  </div>
</template>
