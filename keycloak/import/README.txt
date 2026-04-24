Placez ici votre export de realm Keycloak (ex: realm-export.json).

Comment generer le fichier :
  1. Lancez votre Keycloak manuel (http://localhost:8282)
  2. Admin console > Realm settings > Action (haut a droite) > Partial export
  3. Cochez "Include groups and roles" ET "Include clients"
  4. Cliquez Export -> telecharge realm-export.json
  5. Copiez le fichier ici : keycloak/import/realm-export.json

Au prochain `docker compose up`, le service keycloak montera ce dossier
sur /opt/keycloak/data/import et executera `start-dev --import-realm`
qui recree automatiquement le realm, les clients, roles, users.

IMPORTANT : les mots de passe des utilisateurs ne sont PAS exportes par
defaut. Apres l'import, vous devrez reinitialiser le mot de passe de user1
depuis la console admin (ou utiliser une full export via kc.sh export).
