CREATE TABLE businesses (
  id uuid PRIMARY KEY,
  name varchar(160) NOT NULL,
  address varchar(500) NOT NULL,
  city varchar(100) NOT NULL,
  state varchar(100) NOT NULL,
  postal_code varchar(12) NOT NULL,
  latitude numeric(9,6),
  longitude numeric(9,6),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  CHECK ((latitude IS NULL) = (longitude IS NULL)),
  CHECK (latitude BETWEEN -90 AND 90),
  CHECK (longitude BETWEEN -180 AND 180)
);

CREATE TABLE users (
  id uuid PRIMARY KEY,
  business_id uuid NOT NULL REFERENCES businesses(id),
  name varchar(120) NOT NULL,
  email varchar(254) NOT NULL UNIQUE,
  credential_hash varchar(255) NOT NULL,
  role varchar(20) NOT NULL DEFAULT 'USER' CHECK (role IN ('USER','ADMIN')),
  status varchar(20) NOT NULL DEFAULT 'ACTIVE'
    CHECK (status IN ('ACTIVE','DISABLED')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX users_business_idx ON users(business_id);

CREATE TABLE listings (
  id uuid PRIMARY KEY,
  business_id uuid NOT NULL REFERENCES businesses(id),
  created_by uuid NOT NULL REFERENCES users(id),
  category varchar(20) NOT NULL CHECK (category IN ('METAL','PLASTIC','TEXTILE','PAPER')),
  material varchar(100) NOT NULL,
  unit varchar(10) NOT NULL CHECK (unit IN ('KG','TONNE','PIECE')),
  remaining_quantity numeric(18,3) NOT NULL CHECK (remaining_quantity >= 0),
  price_per_unit numeric(18,2) NOT NULL CHECK (price_per_unit > 0),
  quality varchar(20) NOT NULL CHECK (quality IN ('A','B','C')),
  description text NOT NULL,
  location varchar(500) NOT NULL,
  latitude numeric(9,6),
  longitude numeric(9,6),
  image_key varchar(500),
  status varchar(20) NOT NULL DEFAULT 'DRAFT'
    CHECK (status IN ('DRAFT','ACTIVE','PAUSED','CLOSED','REMOVED')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  CHECK ((latitude IS NULL) = (longitude IS NULL)),
  CHECK (latitude BETWEEN -90 AND 90),
  CHECK (longitude BETWEEN -180 AND 180)
);
CREATE INDEX listings_business_idx ON listings(business_id);
CREATE INDEX listings_browse_idx ON listings(status, category, created_at DESC);

CREATE TABLE requirements (
  id uuid PRIMARY KEY,
  business_id uuid NOT NULL REFERENCES businesses(id),
  created_by uuid NOT NULL REFERENCES users(id),
  category varchar(20) NOT NULL CHECK (category IN ('METAL','PLASTIC','TEXTILE','PAPER')),
  material varchar(100) NOT NULL,
  unit varchar(10) NOT NULL CHECK (unit IN ('KG','TONNE','PIECE')),
  quantity numeric(18,3) NOT NULL CHECK (quantity > 0),
  minimum_quality varchar(20) NOT NULL CHECK (minimum_quality IN ('A','B','C')),
  min_price numeric(18,2) NOT NULL CHECK (min_price >= 0),
  max_price numeric(18,2) NOT NULL CHECK (max_price >= min_price AND max_price > 0),
  location varchar(500) NOT NULL,
  latitude numeric(9,6),
  longitude numeric(9,6),
  description text,
  status varchar(20) NOT NULL DEFAULT 'DRAFT'
    CHECK (status IN ('DRAFT','ACTIVE','CLOSED')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now(),
  CHECK ((latitude IS NULL) = (longitude IS NULL)),
  CHECK (latitude BETWEEN -90 AND 90),
  CHECK (longitude BETWEEN -180 AND 180)
);
CREATE INDEX requirements_business_idx ON requirements(business_id, status);

CREATE TABLE offers (
  id uuid PRIMARY KEY,
  listing_id uuid NOT NULL REFERENCES listings(id),
  requirement_id uuid REFERENCES requirements(id),
  buyer_business_id uuid NOT NULL REFERENCES businesses(id),
  created_by uuid NOT NULL REFERENCES users(id),
  previous_offer_id uuid UNIQUE REFERENCES offers(id),
  quantity numeric(18,3) NOT NULL CHECK (quantity > 0),
  price_per_unit numeric(18,2) NOT NULL CHECK (price_per_unit > 0),
  status varchar(20) NOT NULL CHECK
    (status IN ('PENDING','SUPERSEDED','ACCEPTED','REJECTED','WITHDRAWN')),
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX offers_listing_idx ON offers(listing_id, created_at DESC);
CREATE INDEX offers_buyer_idx ON offers(buyer_business_id, created_at DESC);

CREATE TABLE deals (
  id uuid PRIMARY KEY,
  offer_id uuid NOT NULL UNIQUE REFERENCES offers(id),
  status varchar(20) NOT NULL DEFAULT 'CONFIRMED'
    CHECK (status IN ('CONFIRMED','COMPLETED','CANCELLED')),
  created_at timestamptz NOT NULL DEFAULT now(),
  updated_at timestamptz NOT NULL DEFAULT now()
);
CREATE INDEX deals_status_idx ON deals(status);
