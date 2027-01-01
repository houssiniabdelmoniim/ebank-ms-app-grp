import {HttpInterceptorFn} from '@angular/common/http';
import {inject} from '@angular/core';
import {from, switchMap} from 'rxjs';
import {environment} from '../../environments/environment';
import {AuthService} from '../services/auth';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  // Le token ne doit jamais partir vers un autre serveur que la Gateway
  if (!req.url.startsWith(`${environment.gatewayUrl}/`)) return next(req);

  return from(inject(AuthService).getToken()).pipe(
    switchMap(token => next(token
      ? req.clone({setHeaders: {Authorization: `Bearer ${token}`}})
      : req))
  );
};
