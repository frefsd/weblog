<script setup>
import { computed, ref, shallowRef } from 'vue'
import { useDocumentVisibility, useIntersectionObserver } from '@vueuse/core'
import { ArrowDownIcon, PauseIcon, PlayIcon, SparklesIcon } from '@heroicons/vue/24/outline'

defineProps({
    introduction: { type: String, default: '' },
})

const heroElement = ref(null)
const heroVisible = shallowRef(true)
const motionPaused = shallowRef(false)
const documentVisibility = useDocumentVisibility()
const shouldPauseMotion = computed(() => motionPaused.value || !heroVisible.value || documentVisibility.value !== 'visible')
const motionLabel = computed(() => motionPaused.value ? '播放背景动画' : '暂停背景动画')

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
        <div class="hero-grid" aria-hidden="true"></div>
        <div class="hero-scan" aria-hidden="true"></div>
        <div class="hero-beams" aria-hidden="true"></div>
        <div class="site-width hero-content">
            <p class="hero-eyebrow"><span class="hero-status" aria-hidden="true"></span> SYSTEM ONLINE · AI TECH JOURNAL</p>
            <h1 id="blog-headline">开发笔记<span>与技术实践</span></h1>
            <p v-if="introduction">{{ introduction }}</p>
            <div class="hero-actions">
                <a href="#latest-articles" class="hero-action hero-action--primary" @click.prevent="showArticles">
                    浏览文章 <ArrowDownIcon aria-hidden="true" />
                </a>
                <RouterLink to="/ai" class="hero-action">
                    问小智 <SparklesIcon aria-hidden="true" />
                </RouterLink>
            </div>
        </div>
        <div class="hero-corner">
            <span class="hero-coord">HUD // 31.23°N · 121.47°E</span>
            <button
                type="button"
                class="hero-motion-toggle"
                :aria-label="motionLabel"
                :title="motionLabel"
                @click="motionPaused = !motionPaused"
            >
                <PlayIcon v-if="motionPaused" aria-hidden="true" />
                <PauseIcon v-else aria-hidden="true" />
            </button>
        </div>
    </section>
</template>

<style scoped>
.blog-hero {
    --hero-height: clamp(350px, 29vw, 450px);
    position: relative;
    isolation: isolate;
    display: grid;
    align-items: center;
    overflow: hidden;
    min-height: var(--hero-height);
    background: var(--wb-nav-bg);
    color: var(--wb-nav-text);
    border-bottom: 1px solid var(--wb-line-strong);
}

.hero-grid {
    position: absolute;
    z-index: -3;
    inset: 0;
    background:
        radial-gradient(ellipse 70% 95% at 78% 48%, rgba(46, 230, 197, 0.16), transparent 72%),
        radial-gradient(ellipse 48% 72% at 18% 22%, rgba(85, 200, 232, 0.1), transparent 78%),
        linear-gradient(90deg, var(--hud-grid-line) 1px, transparent 1px),
        linear-gradient(var(--hud-grid-line) 1px, transparent 1px);
    background-size: auto, auto, var(--hud-grid-size) var(--hud-grid-size), var(--hud-grid-size) var(--hud-grid-size);
    mask-image: linear-gradient(90deg, #000 20%, #000c 100%);
}

.hero-beams {
    position: absolute;
    z-index: -2;
    inset: 0;
    background:
        linear-gradient(112deg, transparent 54%, rgba(46, 230, 197, 0.08) 54.2%, transparent 54.5%, transparent 68%, rgba(85, 200, 232, 0.07) 68.2%, transparent 68.5%),
        linear-gradient(180deg, transparent 0%, rgba(6, 11, 18, 0.12) 58%, rgba(6, 11, 18, 0.75) 100%);
    pointer-events: none;
}

.hero-scan {
    position: absolute;
    z-index: -1;
    inset: 0;
    background: linear-gradient(180deg, transparent, rgba(46, 230, 197, 0.09) 48%, transparent 52%);
    height: 32%;
    opacity: 0.6;
    pointer-events: none;
}

.blog-hero::before {
    content: "";
    position: absolute;
    z-index: -1;
    top: 18px;
    right: var(--wb-gutter);
    width: 22px;
    height: 22px;
    border-top: 2px solid var(--wb-nav-accent);
    border-right: 2px solid var(--wb-nav-accent);
    opacity: 0.7;
    pointer-events: none;
}

.blog-hero::after {
    content: "";
    position: absolute;
    z-index: -1;
    inset: 0;
    background: linear-gradient(90deg, var(--wb-nav-bg) 0%, transparent 48%, rgba(6, 11, 18, 0.35) 100%);
    pointer-events: none;
}

.hero-content { padding-block: clamp(36px, 5vw, 68px); }

.hero-eyebrow {
    display: inline-flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 14px;
    color: var(--wb-nav-accent);
    font: 600 0.74rem/1.2 var(--wb-mono);
    letter-spacing: 0.14em;
    text-transform: uppercase;
}

.hero-status {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: var(--wb-nav-accent);
    box-shadow: 0 0 10px var(--wb-nav-accent);
}

.hero-content h1 {
    max-width: 9em;
    padding-inline-start: 0.32em;
    border-inline-start: clamp(4px, 0.52vw, 7px) solid var(--wb-nav-accent);
    font: 700 clamp(3.15rem, 5.1vw, 5rem)/1.09 var(--wb-display);
    letter-spacing: 0.015em;
    overflow-wrap: anywhere;
    text-shadow: 0 3px 25px #02060e80;
}

.hero-content h1 span { display: block; }
.hero-content > p:not(.hero-eyebrow) {
    max-width: min(33ch, 57%);
    margin-top: 18px;
    color: var(--wb-nav-muted);
    font: 500 clamp(1rem, 1.7vw, 1.4rem)/1.65 var(--wb-display);
    overflow-wrap: anywhere;
    text-shadow: 0 2px 14px #02060e;
}

.hero-actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: clamp(20px, 2.3vw, 32px); }
.hero-action {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-width: clamp(120px, 11vw, 166px);
    min-height: 46px;
    padding: 5px 13px;
    border: 1px solid var(--wb-line-strong);
    border-radius: 5px;
    background: rgba(11, 20, 30, 0.88);
    color: var(--wb-nav-text);
    font-size: clamp(0.9rem, 1.2vw, 1rem);
    font-weight: 650;
    transition: background-color 180ms ease, border-color 180ms ease, color 180ms ease, box-shadow 180ms ease;
}

.hero-action svg { width: 17px; height: 17px; }
.hero-action:hover { border-color: var(--wb-nav-accent); color: var(--wb-nav-accent); box-shadow: 0 0 14px var(--wb-glow); }
.hero-action--primary { background: var(--wb-nav-accent); border-color: var(--wb-nav-accent); color: var(--wb-accent-ink); box-shadow: 0 0 18px var(--wb-glow); }
.hero-action--primary:hover { background: color-mix(in srgb, var(--wb-nav-accent) 82%, #ffffff); color: var(--wb-accent-ink); box-shadow: 0 0 22px var(--wb-glow); }
.hero-action:focus-visible,
.hero-motion-toggle:focus-visible { outline-color: var(--wb-nav-accent); }

.hero-corner {
    position: absolute;
    right: var(--wb-gutter);
    bottom: 9px;
    display: flex;
    align-items: center;
    gap: 8px;
}

.hero-coord {
    display: inline-flex;
    align-items: center;
    gap: 4px;
    min-height: 28px;
    padding-inline: 8px;
    border: 1px solid var(--wb-line);
    border-radius: 4px;
    background: rgba(7, 19, 28, 0.9);
    color: var(--wb-nav-muted);
    font: 500 0.71rem/1.2 var(--wb-mono);
    letter-spacing: 0.04em;
    white-space: nowrap;
}

.hero-motion-toggle {
    display: none;
    width: 44px;
    height: 44px;
    place-items: center;
    border: 1px solid var(--wb-line-strong);
    border-radius: 5px;
    background: rgba(7, 19, 28, 0.9);
    color: var(--wb-nav-text);
    cursor: pointer;
    transition: background-color 150ms ease, color 150ms ease, border-color 150ms ease;
}

.hero-motion-toggle:hover { background: var(--wb-panel); border-color: var(--wb-nav-accent); color: var(--wb-nav-accent); }
.hero-motion-toggle svg { width: 18px; height: 18px; }

@media (prefers-reduced-motion: no-preference) {
    .hero-motion-toggle { display: grid; }
    .hero-scan { animation: hero-scan 9s linear -2s infinite; }
    .hero-status { animation: status-pulse 2.8s ease-in-out infinite; }
}

.is-motion-paused .hero-scan,
.is-motion-paused .hero-status { animation-play-state: paused; }

@keyframes hero-scan {
    from { transform: translateY(-110%); }
    to { transform: translateY(420%); }
}

@keyframes status-pulse {
    0%, 100% { opacity: 0.55; }
    50% { opacity: 1; }
}

@media (max-width: 760px) {
    .blog-hero { --hero-height: clamp(321px, 61vw, 385px); }
    .hero-grid { mask-image: none; }
    .blog-hero::after {
        background: linear-gradient(180deg, rgba(7, 19, 28, 0.12) 0%, rgba(7, 19, 28, 0.75) 100%);
    }
    .hero-content { padding-block: 35px 59px; }
    .hero-content h1 { font-size: clamp(2.52rem, 10.5vw, 4rem); }
    .hero-content > p:not(.hero-eyebrow) { max-width: 23em; margin-top: 14px; }
    .hero-actions { gap: 8px; margin-top: 18px; }
}

@media (pointer: coarse) {
    .hero-corner { bottom: 5px; }
}
</style>
