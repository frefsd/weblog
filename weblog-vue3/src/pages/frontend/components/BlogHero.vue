<script setup>
import { computed, ref, shallowRef } from 'vue'
import { useDocumentVisibility, useIntersectionObserver } from '@vueuse/core'
import { ArrowDownIcon, SparklesIcon } from '@heroicons/vue/24/outline'
import CosmicHeroCanvas from '@/components/tech/CosmicHeroCanvas.vue'

defineProps({
    introduction: { type: String, default: '' },
})

const heroElement = ref(null)
const heroVisible = shallowRef(true)
const documentVisibility = useDocumentVisibility()
const shouldPauseMotion = computed(() => !heroVisible.value || documentVisibility.value !== 'visible')

useIntersectionObserver(heroElement, ([entry]) => {
    heroVisible.value = entry.isIntersecting
}, { rootMargin: '-60px 0px 0px 0px', threshold: 0 })

function showArticles() {
    const articles = document.getElementById('latest-articles')
    articles?.focus({ preventScroll: true })
    articles?.scrollIntoView({ behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'auto' : 'smooth' })
}
</script>

<template>
    <section ref="heroElement" class="blog-hero" :class="{ 'is-motion-paused': shouldPauseMotion }" aria-labelledby="blog-headline">
        <CosmicHeroCanvas />
        <div class="hero-scrim" aria-hidden="true"></div>
        <div class="site-width hero-content">
            <span class="hero-eyebrow">
                <span class="eyebrow-orbit" aria-hidden="true"></span>
                DIGITAL UNIVERSE · 轨道观测站
            </span>
            <h1 id="blog-headline">
                在数字宇宙中<span>记录技术与成长</span>
            </h1>
            <p v-if="introduction" class="hero-introduction">{{ introduction }}</p>
            <p v-else class="hero-introduction">
                聚焦 Java、Spring Boot、Vue 3 与 AI 工程实践，以源码分析与项目复盘沉淀可复用的技术坐标。
            </p>
            <div class="hero-directions" aria-label="技术方向">
                <span>Java / Spring Boot</span>
                <span>Vue 3 / Naive UI</span>
                <span>Spring AI / Tool Calling</span>
            </div>
            <div class="hero-actions">
                <a href="#latest-articles" class="hero-action hero-action--primary" @click.prevent="showArticles">
                    浏览文章 <ArrowDownIcon aria-hidden="true" />
                </a>
                <RouterLink to="/ai" class="hero-action">
                    问小智 <SparklesIcon aria-hidden="true" />
                </RouterLink>
            </div>
        </div>
        <div class="hero-horizon" aria-hidden="true"></div>
    </section>
</template>

<style scoped>
.blog-hero {
    --hero-height: clamp(380px, 31vw, 480px);
    position: relative;
    display: grid;
    align-items: center;
    overflow: hidden;
    min-height: var(--hero-height);
    color: var(--wb-text);
    border-bottom: 1px solid var(--wb-line);
    background: linear-gradient(135deg, #060b14 0%, #0a1120 52%, #0e1a2e 100%);
}

html:not(.dark) .blog-hero {
    color: #10233b;
    background: linear-gradient(135deg, #eaf2fc 0%, #f2f7fd 52%, #e3edf9 100%);
}

.hero-scrim {
    position: absolute;
    inset: 0;
    z-index: 1;
    pointer-events: none;
    background:
        linear-gradient(90deg, rgba(6, 11, 20, 0.86) 0%, rgba(6, 11, 20, 0.62) 42%, rgba(6, 11, 20, 0.12) 76%, transparent 100%),
        linear-gradient(180deg, transparent 62%, rgba(6, 11, 20, 0.72) 100%);
}

html:not(.dark) .hero-scrim {
    background:
        linear-gradient(90deg, rgba(242, 247, 253, 0.94) 0%, rgba(242, 247, 253, 0.78) 44%, rgba(242, 247, 253, 0.26) 76%, transparent 100%),
        linear-gradient(180deg, transparent 64%, rgba(232, 240, 250, 0.72) 100%);
}

.hero-horizon {
    position: absolute;
    inset-inline: 0;
    bottom: 0;
    z-index: 2;
    height: 1px;
    pointer-events: none;
    background: linear-gradient(90deg, transparent, var(--wb-accent) 18%, var(--wb-cyan) 52%, transparent);
    opacity: 0.7;
}

.hero-content {
    position: relative;
    z-index: 2;
    padding-block: clamp(44px, 5.5vw, 72px);
}

.hero-eyebrow {
    display: inline-flex;
    align-items: center;
    gap: 9px;
    margin-bottom: 16px;
    padding: 5px 13px;
    border: 1px solid var(--wb-line-strong);
    border-radius: 999px;
    background: var(--wb-glass-strong);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    color: var(--wb-accent);
    font: 650 0.72rem/1.3 var(--wb-mono);
    letter-spacing: 0.08em;
}

.eyebrow-orbit {
    width: 7px;
    height: 7px;
    flex: none;
    border: 1px solid var(--wb-accent);
    border-radius: 50%;
    box-shadow: 0 0 9px var(--wb-accent);
}

.hero-content h1 {
    max-width: 15em;
    font: 780 clamp(2.4rem, 4.3vw, 4rem)/1.16 var(--wb-display);
    letter-spacing: -0.025em;
}

.hero-content h1 span {
    display: block;
    background: linear-gradient(96deg, var(--wb-accent) 0%, var(--wb-cyan) 58%, var(--wb-violet) 100%);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
}

.hero-introduction {
    max-width: min(46ch, 62%);
    margin-top: 18px;
    color: var(--wb-muted);
    font-size: clamp(0.98rem, 1.35vw, 1.14rem);
    line-height: 1.75;
    text-shadow: 0 1px 12px rgba(6, 11, 20, 0.25);
}

html:not(.dark) .hero-introduction { color: #40536b; text-shadow: none; }

.hero-directions {
    display: flex;
    flex-wrap: wrap;
    gap: 6px 8px;
    margin-top: 18px;
}

.hero-directions span {
    padding: 4px 10px;
    border: 1px solid var(--wb-line);
    border-radius: 6px;
    background: var(--wb-glass);
    color: var(--wb-dim);
    font: 600 0.76rem/1.4 var(--wb-mono);
}

.hero-actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: clamp(22px, 2.4vw, 32px); }
.hero-action {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-width: 132px;
    min-height: 44px;
    padding: 6px 16px;
    border: 1px solid var(--wb-line-strong);
    border-radius: 10px;
    background: var(--wb-glass-strong);
    backdrop-filter: blur(12px);
    -webkit-backdrop-filter: blur(12px);
    color: var(--wb-text);
    font-size: 0.95rem;
    font-weight: 650;
    transition: background-color 180ms ease, border-color 180ms ease, color 180ms ease, transform 180ms ease;
}
.hero-action svg { width: 17px; height: 17px; }
.hero-action:hover { border-color: var(--wb-accent); color: var(--wb-accent); }
.hero-action--primary {
    border-color: var(--wb-accent);
    background: var(--wb-accent);
    color: var(--wb-accent-ink);
    box-shadow: 0 0 22px var(--wb-accent-soft);
}
.hero-action--primary:hover { color: var(--wb-accent-ink); filter: brightness(1.08); }

@media (hover: hover) and (pointer: fine) and (prefers-reduced-motion: no-preference) {
    .hero-action:hover { transform: translateY(-2px); }
}

@media (max-width: 760px) {
    .blog-hero { --hero-height: clamp(360px, 74vw, 440px); }
    .hero-content { padding-block: 36px 46px; }
    .hero-content h1 { font-size: clamp(2.1rem, 8.6vw, 3.2rem); }
    .hero-introduction { max-width: 100%; margin-top: 14px; }
    .hero-directions { margin-top: 14px; }
    .hero-actions { gap: 8px; margin-top: 20px; }
}
</style>
