import { Component, inject } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { ConfirmDialogModule } from 'primeng/confirmdialog';
import { ToastModule } from 'primeng/toast';
import { ThemeService } from './core/theme.service';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, ToastModule, ConfirmDialogModule],
  template: `
    <p-toast position="top-right" />
    <p-confirmdialog />
    <router-outlet />
  `
})
export class App {
  // Instantiated eagerly so the stored theme is applied before the first paint of any page.
  protected readonly theme = inject(ThemeService);
}
