<script setup>
import { computed, ref, shallowRef } from 'vue'
import { useDocumentVisibility, useIntersectionObserver } from '@vueuse/core'
import { ArrowDownIcon, SparklesIcon } from '@heroicons/vue/24/outline'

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
        <div class="site-width hero-content">
            <span class="hero-eyebrow">开发笔记 · 技术实践</span>
            <h1 id="blog-headline">记录技术<span>与成长的每一页</span></h1>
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
    </section>
</template>

<style scoped>
.blog-hero {
    --hero-height: clamp(320px, 27vw, 400px);
    position: relative;
    display: grid;
    align-items: center;
    overflow: hidden;
    min-height: var(--hero-height);
    background:
        radial-gradient(ellipse 60% 80% at 85% 20%, rgba(24, 160, 88, 0.12), transparent 70%),
        linear-gradient(135deg, var(--wb-panel), var(--wb-bg));
    color: var(--wb-text);
    border-bottom: 1px solid var(--wb-line);
}

.hero-content { padding-block: clamp(36px, 5vw, 64px); }

.hero-eyebrow {
    display: inline-flex;
    align-items: center;
    margin-bottom: 14px;
    padding: 4px 12px;
    border-radius: 999px;
    background: var(--wb-accent-soft);
    color: var(--wb-accent);
    font-size: 0.78rem;
    font-weight: 700;
}

.hero-content h1 {
    max-width: 14em;
    font: 800 clamp(2.6rem, 4.6vw, 4.2rem)/1.18 var(--wb-display);
    letter-spacing: -0.02em;
}

.hero-content h1 span { display: block; color: var(--wb-accent); }
.hero-content p {
    max-width: min(36ch, 60%);
    margin-top: 18px;
    color: var(--wb-muted);
    font-size: clamp(1rem, 1.5vw, 1.2rem);
    line-height: 1.7;
}

.hero-actions { display: flex; flex-wrap: wrap; gap: 12px; margin-top: clamp(20px, 2.3vw, 32px); }
.hero-action {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    min-width: 132px;
    min-height: 44px;
    padding: 6px 16px;
    border: 1px solid var(--wb-line-strong);
    border-radius: 8px;
    background: var(--wb-panel);
    color: var(--wb-text);
    font-size: 0.95rem;
    font-weight: 650;
    transition: background-color 180ms ease, border-color 180ms ease, color 180ms ease;
}
.hero-action svg { width: 17px; height: 17px; }
.hero-action:hover { border-color: var(--wb-accent); color: var(--wb-accent); }
.hero-action--primary { background: var(--wb-accent); border-color: var(--wb-accent); color: var(--wb-accent-ink); }
.hero-action--primary:hover { background: var(--wb-accent); color: var(--wb-accent-ink); filter: brightness(1.08); }

@media (max-width: 760px) {
    .blog-hero { --hero-height: clamp(300px, 62vw, 360px); }
    .hero-content { padding-block: 32px 44px; }
    .hero-content h1 { font-size: clamp(2.25rem, 9.5vw, 3.4rem); }
    .hero-content p { max-width: 100%; margin-top: 14px; }
    .hero-actions { gap: 8px; margin-top: 20px; }
}
</style>
