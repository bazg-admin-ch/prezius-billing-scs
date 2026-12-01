## script requires following env variables:
# ACCESS_TOKEN to use in the rest call
# PREZIUS_BILLING_URL

if [ -z "$ACCESS_TOKEN" ]
then
  echo "ACCESS_TOKEN env variable missing"
  exit 1
fi

if [ -z "$PREZIUS_BILLING_URL" ]
then
  echo "PREZIUS_BILLING_URL env variable missing"
  exit 1
fi

if [ "$#" -lt 1 ]; then
    echo "usage: $0 <order business id> [<order business ids...>]"
fi

for orderBusinessId in "$@"
do
    curl -X POST "$PREZIUS_BILLING_URL/api/invoices/create-item?orderBusinessId=$orderBusinessId" \
        -H "Authorization: Bearer $ACCESS_TOKEN" \
        -H "accept: */*" \
        -f || echo "Request failed for order $orderBusinessId"
done

