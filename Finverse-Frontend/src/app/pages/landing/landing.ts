import {
  Component,
  ElementRef,
  ViewChild,
  AfterViewInit,
  OnDestroy,
  ChangeDetectorRef,
  inject,
  HostListener
} from '@angular/core';

import { RouterLink } from '@angular/router';




type EcosystemNode = 'customer' | 'merchant' | 'bank';
type FeatureType = 'wallet' | 'transfers' | 'merchant' | 'security';

@Component({
  selector: 'app-landing',
  imports: [RouterLink],
  templateUrl: './landing.html',
  styleUrl: './landing.scss',
})


export class Landing implements AfterViewInit, OnDestroy {

private cdr = inject(ChangeDetectorRef);


// Scroll-driven day-to-night theme
scrollProgress = -1;

private scrollTicking = false;

private prefersReducedMotion = window.matchMedia(
  '(prefers-reduced-motion: reduce)'
).matches;


  // Wallet's default 3D angle
  walletTiltX = 13;
  walletTiltY = -15;

  // Wallet flip state
  walletFlipped = false;

  // Currently selected ecosystem node
  activeNode: EcosystemNode | null = null;


  // Mouse-responsive wallet movement
  onSceneMouseMove(event: PointerEvent): void {

    // Only respond to a mouse, not touch input
    if (event.pointerType !== 'mouse') {
      return;
    }

    const scene = event.currentTarget as HTMLElement;
    const rect = scene.getBoundingClientRect();

    const x = ((event.clientX - rect.left) / rect.width) * 2 - 1;
    const y = ((event.clientY - rect.top) / rect.height) * 2 - 1;

    this.walletTiltX = 13 - (y * 8);
    this.walletTiltY = -15 + (x * 13);
  }

isCardSpinning = false;

spinCard(): void {
  this.isCardSpinning = false;
  this.cdr.detectChanges();

  requestAnimationFrame(() => {
    this.isCardSpinning = true;
    this.cdr.detectChanges();
  });
}

onCardSpinEnd(event: AnimationEvent): void {
  if (event.animationName === 'cardSpinY') {
    this.isCardSpinning = false;
  }
}



  // Return wallet to its default position
  resetWalletTilt(): void {
    this.walletTiltX = 13;
    this.walletTiltY = -15;
  }


  // Flip wallet
  toggleWalletFlip(): void {
    this.walletFlipped = !this.walletFlipped;
  }


  // Keyboard support for wallet
  onWalletKeydown(event: KeyboardEvent): void {

    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault();
      this.toggleWalletFlip();
    }
  }


  // Select an ecosystem node
  selectNode(node: EcosystemNode): void {
    this.activeNode = node;
  }


  // Close the information panel
  closeNodeDetails(): void {
    this.activeNode = null;
  }


  // Keyboard support for ecosystem nodes
  onNodeKeydown(event: KeyboardEvent, node: EcosystemNode): void {

    if (event.key === 'Enter' || event.key === ' ') {
      event.preventDefault();
      this.selectNode(node);
    }
  }

  activeFeature: FeatureType = 'wallet';


 

selectFeature(feature: FeatureType): void {
  this.activeFeature = feature;
}

 expandedTransaction: number | null = null;

// Expand or collapse a transaction
toggleTransaction(id: number): void {

  if (this.expandedTransaction === id) {
    this.expandedTransaction = null;
  } else {
    this.expandedTransaction = id;
  }

}



// Statistics animation
@ViewChild('statisticsSection')
statisticsSection!: ElementRef<HTMLElement>;

statsAnimated = false;

walletCount = 0;
connectedLayersCount = 0;
coreExperiencesCount = 0;
visibilityCount = 0;

private statsObserver: IntersectionObserver | null = null;
private statsAnimationFrame: number | null = null;


// Detect when statistics section enters viewport
ngAfterViewInit(): void {

  if (typeof IntersectionObserver === 'undefined') {
    this.animateStatistics();
    return;
  }

  this.statsObserver = new IntersectionObserver(
    (entries) => {

      if (entries.some(entry => entry.isIntersecting)) {

        this.statsObserver?.disconnect();
        this.statsObserver = null;

        this.animateStatistics();
      }

    },
    {
      threshold: 0.25
    }
  );

  this.statsObserver.observe(
    this.statisticsSection.nativeElement
  );
}

animateStatistics(): void {

  this.statsAnimated = true;

  const targets = {
    wallet: 1,
    layers: 3,
    experiences: 4,
    visibility: 360
  };

  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {

    this.walletCount = targets.wallet;
    this.connectedLayersCount = targets.layers;
    this.coreExperiencesCount = targets.experiences;
    this.visibilityCount = targets.visibility;

    this.cdr.detectChanges();
    return;
  }

  const duration = 3000;
  const startTime = performance.now();

  const updateCounters = (currentTime: number): void => {

    const elapsed = currentTime - startTime;
    const progress = Math.min(elapsed / duration, 1);

    const easedProgress = progress * progress * (3 - 2 * progress);

    this.walletCount = Math.round(targets.wallet * easedProgress);
    this.connectedLayersCount = Math.round(targets.layers * easedProgress);
    this.coreExperiencesCount = Math.round(targets.experiences * easedProgress);
    this.visibilityCount = Math.round(targets.visibility * easedProgress);

    this.cdr.detectChanges();

    if (progress < 1) {
      this.statsAnimationFrame = requestAnimationFrame(updateCounters);
    } else {
      this.statsAnimationFrame = null;
    }
  };

  this.statsAnimationFrame = requestAnimationFrame(updateCounters);
}


// Clean up when component is destroyed
ngOnDestroy(): void {

  this.statsObserver?.disconnect();

  if (this.statsAnimationFrame !== null) {
    cancelAnimationFrame(this.statsAnimationFrame);
  }

}

featureWalletTiltX = 0;
featureWalletTiltY = 0;

onFeatureWalletMove(event: PointerEvent): void {
 if (event.pointerType !== 'mouse' || this.featureWalletFlipped) return;

  const card = event.currentTarget as HTMLElement;
  const rect = card.getBoundingClientRect();

  const x = (event.clientX - rect.left) / rect.width;
  const y = (event.clientY - rect.top) / rect.height;

  this.featureWalletTiltX = (0.5 - y) * 18;
  this.featureWalletTiltY = (x - 0.5) * 24;
}

resetFeatureWalletTilt(): void {
  this.featureWalletTiltX = 0;
  this.featureWalletTiltY = 0;
}

featureWalletFlipped = false;

toggleFeatureWalletFlip(): void {
  this.featureWalletFlipped = !this.featureWalletFlipped;
}



// Update theme based on page scroll progress
@HostListener('window:scroll')
onWindowScroll(): void {

  if (this.prefersReducedMotion || this.scrollTicking) {
    return;
  }

  this.scrollTicking = true;

  requestAnimationFrame(() => {
const sectionStart = document.getElementById('experience');
const sectionEnd = document.getElementById('security');

if (sectionStart && sectionEnd) {

  const startY =
    sectionStart.getBoundingClientRect().top + window.scrollY;

  const endY =
    sectionEnd.getBoundingClientRect().bottom +
    window.scrollY - window.innerHeight;

  if (window.scrollY < startY) {
    this.scrollProgress = -1;
  } else {
    this.scrollProgress = Math.min(
      1,
      Math.max(0, (window.scrollY - startY) / Math.max(1, endY - startY))
    );
  }

} else {
  this.scrollProgress = -1;
}

this.scrollTicking = false;
this.cdr.detectChanges();
  });
}


cinematicMode = false;

toggleCinematicMode(): void {
  this.cinematicMode = !this.cinematicMode;
}

}

