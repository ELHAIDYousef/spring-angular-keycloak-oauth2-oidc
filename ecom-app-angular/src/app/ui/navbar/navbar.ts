import { Component, effect, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import Keycloak from 'keycloak-js';
import { KEYCLOAK_EVENT_SIGNAL, KeycloakEventType, ReadyArgs, typeEventArgs } from 'keycloak-angular';

@Component({
  selector: 'app-navbar',
  imports: [RouterLink, RouterLinkActive],
  templateUrl: './navbar.html',
  styleUrl: './navbar.css'
})
export class Navbar {
  private readonly keycloak = inject(Keycloak);
  private readonly keycloakSignal = inject(KEYCLOAK_EVENT_SIGNAL);

  protected readonly authenticated = signal(false);
  protected readonly username = signal('');
  protected readonly isAdmin = signal(false);

  constructor() {
    effect(() => {
      const event = this.keycloakSignal();
      if (event.type === KeycloakEventType.Ready) {
        this.refreshState(typeEventArgs<ReadyArgs>(event.args));
      } else if (event.type === KeycloakEventType.AuthSuccess || event.type === KeycloakEventType.AuthRefreshSuccess) {
        this.refreshState(true);
      } else if (event.type === KeycloakEventType.AuthLogout) {
        this.refreshState(false);
      }
    });
  }

  private refreshState(authenticated: boolean): void {
    this.authenticated.set(authenticated);
    this.username.set(authenticated ? (this.keycloak.tokenParsed?.['preferred_username'] ?? '') : '');
    this.isAdmin.set(authenticated && this.keycloak.hasRealmRole('ADMIN'));
  }

  login(): void {
    this.keycloak.login({ redirectUri: window.location.origin + '/' });
  }

  logout(): void {
    this.keycloak.logout({ redirectUri: window.location.origin + '/' });
  }
}
