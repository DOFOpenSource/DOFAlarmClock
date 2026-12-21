(() => {
    const root = document.documentElement;
    const progress = document.querySelector(".scroll-progress");
    const header = document.querySelector(".site-header");
    const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const revealSelector = [
        ".section-heading",
        ".feature-card",
        ".step-card",
        ".portal-grid > *",
        ".license-section",
        ".doc-card",
        ".docs-hero",
        ".docs-content > section",
        ".docs-pager",
        ".doc-callout",
        ".doc-steps li",
        ".download-meta div"
    ].join(", ");
    const revealItems = Array.from(document.querySelectorAll(revealSelector));

    if (!reduceMotion && "IntersectionObserver" in window) {
        root.classList.add("reveal-enabled");
        const observer = new IntersectionObserver((entries, activeObserver) => {
            entries.forEach((entry, index) => {
                if (!entry.isIntersecting) return;
                entry.target.style.setProperty("--reveal-delay", `${Math.min(index * 45, 180)}ms`);
                entry.target.classList.add("is-visible");
                activeObserver.unobserve(entry.target);
            });
        }, {
            threshold: 0.1,
            rootMargin: "0px 0px -7% 0px"
        });

        revealItems.forEach((item) => {
            item.classList.add("reveal");
            observer.observe(item);
        });
    }

    const section = document.body.dataset.section;
    if (section) {
        document.querySelectorAll(`[data-nav="${section}"]`).forEach((link) => {
            link.setAttribute("aria-current", "page");
        });
    }

    let ticking = false;
    const updateScroll = () => {
        const scrollable = document.documentElement.scrollHeight - window.innerHeight;
        const ratio = scrollable > 0
            ? Math.min(1, Math.max(0, window.scrollY / scrollable))
            : 0;
        if (progress) {
            progress.style.transform = `scaleX(${ratio})`;
        }
        header?.classList.toggle("is-scrolled", window.scrollY > 16);
        ticking = false;
    };

    const requestScrollUpdate = () => {
        if (ticking) return;
        ticking = true;
        window.requestAnimationFrame(updateScroll);
    };

    window.addEventListener("scroll", requestScrollUpdate, { passive: true });
    window.addEventListener("resize", requestScrollUpdate);
    updateScroll();
})();
