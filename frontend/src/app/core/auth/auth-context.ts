import { HttpContextToken } from '@angular/common/http';

export const OMITIR_REDIRECCION_AUTH = new HttpContextToken<boolean>(() => false);
