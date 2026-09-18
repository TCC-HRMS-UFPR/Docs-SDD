#!/bin/bash
set -e

if [ ! -f /etc/ldap/slapd.conf ]; then
  echo "/etc/ldap/slapd.conf not found!!"
  exit 1;
fi

# Set defaults
LDAP_DOMAIN=${LDAP_DOMAIN}
LDAP_ORGANIZATION=${LDAP_ORGANIZATION}
LDAP_ADMIN_PASSWORD=${LDAP_ADMIN_PASSWORD}

echo "REMOVER ESSES COMENTÁRIOS ANTES DE COMMITAR!!"
echo $LDAP_DOMAIN
echo $LDAP_ORGANIZATION
echo $LDAP_ADMIN_PASSWORD

IFS='.' read -ra PARTS <<< "$LDAP_DOMAIN"
DC_STRING=""
for part in "${PARTS[@]}"; do
  DC_STRING="${DC_STRING}dc=${part},"
done
DC_STRING=${DC_STRING%,}

cat > /tmp/init.ldif << EOF
dn: $DC_STRING
objectClass: top
objectClass: dcObject
objectClass: organization
dc: ${PARTS[0]}
o: $LDAP_ORGANIZATION

dn: cn=admin,$DC_STRING
objectClass: simpleSecurityObject
objectClass: organizationalRole
cn: admin
userPassword: $(slappasswd -s "$LDAP_ADMIN_PASSWORD")
EOF

#if [ ! -f /var/lib/ldap/DB_CONFIG ]; then
#  slapadd -f /etc/ldap/slapd.conf -l /tmp/init.ldif
#fi

mkdir /var/run/slapd
touch /var/run/slapd/slapd.pid
chown -R openldap:openldap /var/run/slapd /var/lib/ldap
chmod 644 /var/run/slapd/slapd.pid

#while true; do 
#  echo hey > /dev/null
#done

if [ -f " /tmp/ldap-init-dit.ldif" ]; then
  echo "No DIT init template found!"
else
  echo "Loading DIT init template..."
  echo ${LDAP_INIT_DIT_LDIF} > /tmp/ldap-init-dit.ldif
  chown openldap:openldap /tmp/ldap-init-dit.ldif
  slapadd -f /etc/ldap/slapd.conf -b "dc=volsung,dc=asgard-cloud,dc=net" -l /tmp/ldap-init-dit.ldif
  chown -R openldap:openldap /var/lib/ldap/
fi

echo "Starting slapd..."
exec slapd -d 256 -u openldap -g openldap -f /etc/ldap/slapd.conf