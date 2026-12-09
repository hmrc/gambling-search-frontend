/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package uk.gov.hmrc.gamblingsearchfrontend.connectors

import uk.gov.hmrc.gamblingsearchfrontend.config.AppConfig
import uk.gov.hmrc.gamblingsearchfrontend.models.MGDBusinessSearch
import uk.gov.hmrc.http.HttpReads.Implicits.*
import uk.gov.hmrc.http.client.HttpClientV2
import uk.gov.hmrc.http.{HeaderCarrier, StringContextOps}

import javax.inject.{Inject, Singleton}
import scala.concurrent.{ExecutionContext, Future}

@Singleton
class GamblingConnector @Inject() (
                                    config: AppConfig,
                                    httpClient: HttpClientV2
                                  )(implicit ec: ExecutionContext) {

  private val baseUrl = url"${config.gamblingBackendBaseUrl}/gambling"

  def getMGDBusinessSearch(
                            regime: String,
                            postCode: String,
                            pageSize: Int,
                            pageNo: Int
                          )(using hc: HeaderCarrier): Future[MGDBusinessSearch] =
    httpClient
      .get(url"$baseUrl/registered-business/$regime/$postCode?pageSize=$pageSize&pageNo=$pageNo")
      .execute[MGDBusinessSearch]
}